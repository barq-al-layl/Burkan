package io.github.barqallayl.burkan.feature.connection.model

/** How a shell was reached. The log keeps it, by name, so a report says which way works on the phone it came from. */
enum class ConnectionRoute {
    /** adbd, on the phone's own loopback address. */
    Loopback,

    /** adbd, on the phone's Wi-Fi address, at least once, as loopback did not answer. */
    WifiAddress,

    Shizuku,
}
