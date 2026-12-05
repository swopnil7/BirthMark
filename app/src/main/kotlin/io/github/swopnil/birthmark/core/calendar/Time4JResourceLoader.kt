package io.github.swopnil.birthmark.core.calendar

import java.io.InputStream
import java.net.URI
import java.util.ServiceLoader
import net.time4j.base.ResourceLoader

class Time4JResourceLoader : ResourceLoader() {
    override fun locate(moduleName: String, moduleRef: Class<*>, path: String): URI? {
        val name = if (path.startsWith("/")) path else "/$path"
        val url = moduleRef.getResource(name)
            ?: moduleRef.classLoader?.getResource(path)
            ?: return null
        return url.toURI()
    }

    override fun load(uri: URI?, noCache: Boolean): InputStream? {
        if (uri == null) return null
        val connection = uri.toURL().openConnection()
        connection.useCaches = !noCache
        return connection.getInputStream()
    }

    override fun <S : Any?> services(serviceInterface: Class<S>): Iterable<S> {
        val services = LinkedHashSet<S>()
        ServiceLoader.load(serviceInterface, serviceInterface.classLoader)
            .forEach { services.add(it) }
        return services
    }
}
