package io.github.moseszz007.kokaremote.data

import android.content.Context
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.IOException

class RouterRepository(
	@Suppress("unused") private val context: Context,
	private val store: SecureStore
) {

	fun routers(): List<RouterProfile> = store.routers()

	fun saveRouters(routers: List<RouterProfile>) = store.saveRouters(routers)

	fun activeId(): String? = store.activeId()

	fun setActiveId(id: String?) = store.setActiveId(id)

	fun session(routerId: String): SessionData? = store.session(routerId)

	fun client(profile: RouterProfile): LuciClient =
		LuciClient(profile, store, store.session(profile.id))

	suspend fun login(profile: RouterProfile, password: String): SessionData {
		val client = LuciClient(profile, store)
		val session = client.login(password)
		store.saveSession(profile.id, session)
		return session
	}

	suspend fun logout(profile: RouterProfile) {
		runCatching { client(profile).ubus("session", "destroy") }
		store.clearSession(profile.id)
	}

	fun forget(profile: RouterProfile) {
		store.clearSession(profile.id)
		store.clearPin(profile.host)
	}

	suspend fun dashboard(profile: RouterProfile): Dashboard {
		val c = client(profile)
		val info = c.ubus("system", "info").jsonObject
		val board = runCatching { c.ubus("system", "board").jsonObject }.getOrNull()
		// LuCI ACL не всегда разрешает network.interface.<name>.status,
		// но dump обычно доступен и содержит адреса, протокол и устройство.
		val dump = runCatching {
			val root = c.ubus("network.interface", "dump").jsonObject
			(root["interface"] as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
		}.getOrNull().orEmpty()

		val wan = dump.firstOrNull { it.str("interface") == "wan" }
			?: runCatching { c.ubus("network.interface.wan", "status").jsonObject }.getOrNull()
			?: runCatching { c.ubus("network.interface.wwan", "status").jsonObject }.getOrNull()
			?: dump.firstOrNull {
				it.str("proto") in setOf("pppoe", "dhcp", "dhcpv6") && it.str("interface") != "lan"
			}

		val lan = dump.firstOrNull { it.str("interface") == "lan" }
			?: runCatching { c.ubus("network.interface.lan", "status").jsonObject }.getOrNull()

		val load = info["load"]?.jsonArray?.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: 0.0
		val memory = info["memory"]?.jsonObject
		val memTotal = memory?.get("total")?.jsonPrimitive?.longOrNull ?: 0L
		val memAvailable = memory?.get("available")?.jsonPrimitive?.longOrNull
			?: memory?.get("free")?.jsonPrimitive?.longOrNull
			?: 0L

		var temperature: Double? = null
		for (path in listOf(
			"/sys/class/thermal/thermal_zone0/temp",
			"/sys/class/thermal/thermal_zone1/temp"
		)) {
			val raw = readText(c, path)?.trim()?.toDoubleOrNull() ?: continue
			temperature = if (raw > 1000) raw / 1000.0 else raw
			break
		}

		val leaseMacs = readText(c, "/tmp/dhcp.leases")
			?.lines()
			?.mapNotNull { line ->
				val p = line.trim().split(Regex("\\s+"))
				p.getOrNull(1)?.takeIf { it.contains(":") }
			}
			?.toSet()
			.orEmpty()

		val arpMacs = readText(c, "/proc/net/arp")
			?.lines()
			?.drop(1)
			?.mapNotNull { line ->
				val p = line.trim().split(Regex("\\s+"))
				if (p.size >= 4 && p[3] != "00:00:00:00:00:00" && p[2].contains("0x2")) p[3] else null
			}
			?.toSet()
			.orEmpty()

		val clients = (leaseMacs + arpMacs).size

		return Dashboard(
			hostname = info.str("hostname") ?: board?.str("hostname") ?: profile.name,
			model = board?.str("model"),
			wanUp = wan?.bool("up") == true || wan?.firstIpv4() != null,
			wanIp = wan?.firstIpv4(),
			wanProto = wan?.str("proto"),
			wanDevice = wan?.str("device"),
			lanIp = lan?.firstIpv4(),
			uptime = info.long("uptime") ?: 0L,
			cpuLoad = load,
			memTotal = memTotal,
			memAvailable = memAvailable,
			temperature = temperature,
			clients = clients
		)
	}

	suspend fun interfaces(profile: RouterProfile): List<IfaceInfo> {
		val root = client(profile).ubus("network.interface", "dump").jsonObject
		val array = root["interface"]?.jsonArray ?: JsonArray(emptyList())

		return array.mapNotNull { el ->
			val o = el as? JsonObject ?: return@mapNotNull null
			val stats = o["statistics"]?.jsonObject
			IfaceInfo(
				name = o.str("interface") ?: return@mapNotNull null,
				up = o.bool("up") == true,
				proto = o.str("proto"),
				device = o.str("device"),
				ipv4 = o.firstIpv4(),
				rxBytes = stats?.get("rx_bytes")?.jsonPrimitive?.longOrNull ?: 0L,
				txBytes = stats?.get("tx_bytes")?.jsonPrimitive?.longOrNull ?: 0L,
				uptime = o.long("uptime") ?: 0L
			)
		}.sortedWith(compareByDescending<IfaceInfo> { it.up }.thenBy { it.name })
	}

	suspend fun radios(profile: RouterProfile): List<RadioInfo> {
		val c = client(profile)
		val devicesRoot = c.ubus("iwinfo", "devices").jsonObject
		val devices = devicesRoot["devices"]?.jsonArray ?: JsonArray(emptyList())

		val names = devices.mapNotNull { el ->
			runCatching { el.jsonPrimitive.contentOrNull }.getOrNull()
				?: (el as? JsonObject)?.str("name")
		}

		val sections = runCatching { wirelessSections(c) }.getOrDefault(emptyList())
		val firstSection = sections.firstOrNull()
		val guestSection = sections.firstOrNull { it.guest }

		return names.mapNotNull { device ->
			val info = runCatching {
				c.ubus("iwinfo", "info", buildJsonObject { put("device", device) }).jsonObject
			}.getOrNull() ?: return@mapNotNull null

			val ssid = info.str("ssid").orEmpty()
			val section = sections.firstOrNull { it.ssid == ssid } ?: firstSection

			RadioInfo(
				device = device,
				ssid = ssid,
				channel = info["channel"]?.jsonPrimitive?.intOrNull,
				signal = info["signal"]?.jsonPrimitive?.intOrNull,
				mode = info.str("mode"),
				sectionId = section?.id,
				guest = guestSection != null,
				guestSectionId = guestSection?.id,
				guestEnabled = guestSection != null && !guestSection.disabled
			)
		}
	}

	suspend fun setWifi(profile: RouterProfile, sectionId: String, ssid: String, password: String?) {
		val c = client(profile)
		val values = buildJsonObject {
			put("ssid", ssid)
			if (!password.isNullOrBlank()) {
				put("key", password)
				put("encryption", "psk2")
			}
		}

		c.ubus("uci", "set", buildJsonObject {
			put("config", "wireless")
			put("section", sectionId)
			put("values", values)
		})
		c.ubus("uci", "commit", buildJsonObject { put("config", "wireless") })
		c.exec("wifi", "reload")
	}

	suspend fun setGuest(profile: RouterProfile, sectionId: String, enabled: Boolean) {
		val c = client(profile)
		c.ubus("uci", "set", buildJsonObject {
			put("config", "wireless")
			put("section", sectionId)
			put("values", buildJsonObject { put("disabled", if (enabled) "0" else "1") })
		})
		c.ubus("uci", "commit", buildJsonObject { put("config", "wireless") })
		c.exec("wifi", "reload")
	}

	suspend fun services(profile: RouterProfile): List<ServiceInfo> {
		val root = client(profile).ubus("service", "list").jsonObject
		return root.keys.map { name ->
			val instances = root[name]?.jsonObject?.get("instances")?.jsonObject
			val running = instances?.values?.any { instance ->
				(instance as? JsonObject)?.get("running")?.jsonPrimitive?.booleanOrNull == true
			} ?: false
			ServiceInfo(name, running, instances?.size ?: 0)
		}.sortedWith(compareByDescending<ServiceInfo> { it.running }.thenBy { it.name })
	}

	suspend fun restartService(profile: RouterProfile, name: String): ExecResult {
		return serviceAction(profile, name, "restart")
	}

	suspend fun serviceAction(profile: RouterProfile, name: String, action: String): ExecResult {
		val c = client(profile)
		val result = c.exec("/etc/init.d/$name", action)
		if (result.code != 0 && action != "stop" && action != "disable") {
			val fallback = c.exec("/etc/init.d/$name", "reload")
			if (fallback.code == 0) return fallback
		}
		return result
	}

	suspend fun interfaceAction(profile: RouterProfile, name: String, action: String) {
		client(profile).ubus("network.interface.$name", action)
	}

	suspend fun restartInterface(profile: RouterProfile, name: String) {
		val c = client(profile)
		c.ubus("network.interface.$name", "down")
		delay(1200)
		c.ubus("network.interface.$name", "up")
	}

	suspend fun reboot(profile: RouterProfile) {
		val c = client(profile)
		try {
			c.ubus("system", "reboot")
		} catch (e: Exception) {
			c.exec("reboot")
		}
	}

	suspend fun updateLists(profile: RouterProfile): String {
		val command = profile.updateCommand.ifBlank { "/etc/init.d/zapret restart" }
		val result = client(profile).exec("/bin/sh", "-c", command)
		if (result.code != 0) {
			throw IOException(result.stderr.ifBlank { "Команда завершилась с кодом ${result.code}" })
		}
		return result.stdout.ifBlank { "Готово" }
	}

	suspend fun backup(profile: RouterProfile): ByteArray {
		val c = client(profile)
		val result = c.exec("sysupgrade", "-b", "/tmp/koka-backup.tar.gz")
		if (result.code != 0) {
			throw IOException(result.stderr.ifBlank { "Не удалось создать бэкап" })
		}
		return c.readFile("/tmp/koka-backup.tar.gz")
			?: throw IOException("Роутер не отдал файл бэкапа")
	}

	private suspend fun readText(c: LuciClient, path: String): String? {
		val bytes = runCatching { c.readFile(path) }.getOrNull()
		if (bytes != null) return bytes.toString(Charsets.UTF_8)

		val result = c.exec("cat", path)
		return if (result.code == 0 && result.stdout.isNotBlank()) result.stdout else null
	}

	private suspend fun wirelessSections(c: LuciClient): List<WifiSection> {
		val root = c.ubus("uci", "get", buildJsonObject { put("config", "wireless") }).jsonObject
		val values = (root["values"] as? JsonObject) ?: root

		return values.entries.mapNotNull { (id, el) ->
			val section = el as? JsonObject ?: return@mapNotNull null
			val ssid = section.str("ssid") ?: return@mapNotNull null
			val mode = section.str("mode")
			if (mode != null && mode != "ap") return@mapNotNull null

			val network = section.str("network")
			WifiSection(
				id = id,
				ssid = ssid,
				network = network,
				guest = id.contains("guest", true) ||
					network == "guest" ||
					ssid.contains("guest", true),
				disabled = section.str("disabled") == "1"
			)
		}
	}

	private data class WifiSection(
		val id: String,
		val ssid: String,
		val network: String?,
		val guest: Boolean,
		val disabled: Boolean
	)
}

private fun JsonObject.str(key: String): String? =
	this[key]?.jsonPrimitive?.contentOrNull

private fun JsonObject.long(key: String): Long? =
	this[key]?.jsonPrimitive?.longOrNull

private fun JsonObject.bool(key: String): Boolean? =
	this[key]?.jsonPrimitive?.booleanOrNull

private fun JsonObject.firstIpv4(): String? =
	this["ipv4-address"]?.jsonArray?.firstOrNull()
		?.let { (it as? JsonObject)?.str("address") }

@Suppress("unused")
private fun JsonElement.isNull(): Boolean = this is JsonNull
