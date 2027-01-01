package io.github.barqallayl.burkan.feature.connection.model

import io.github.barqallayl.burkan.core.model.AppError

/** Why the app could not get a shell on the phone. */
sealed interface ConnectionError : AppError {
    /** Wireless debugging needs Wi-Fi, and the phone has none. */
    data object NoWifi : ConnectionError

    /** Wireless debugging is off and the app cannot switch it on, because it lacks the permission. */
    data object WirelessDebuggingOff : ConnectionError

    /** The app switched wireless debugging on and the system switched it straight back off. */
    data object WirelessDebuggingRefused : ConnectionError

    /**
     * Wireless debugging is on and never started. From Android 17 the switch stays on where the system does not allow
     * it, so this is what a network the user has not allowed looks like there.
     */
    data object WirelessDebuggingNotStarted : ConnectionError

    /** The app may not look for services on the network, so it cannot find the port. */
    data object LocalNetworkDenied : ConnectionError

    /** No debugging service was advertised on this phone in time. */
    data object DaemonNotFound : ConnectionError

    /** The daemon answered but does not accept this app's key: pairing is needed again. */
    data object NotAuthorised : ConnectionError

    /** The daemon could not be reached on either address. */
    data object ConnectFailed : ConnectionError

    /** Shizuku is not running, or did not come up in the time given to it. */
    data object ShizukuNotRunning : ConnectionError

    /** Shizuku is running and the user has not allowed Burkan to use it. */
    data object ShizukuNotAllowed : ConnectionError

    /** Shizuku is running and allows Burkan, but its shell did not start. */
    data object ShizukuShellFailed : ConnectionError
}

/** Why pairing did not succeed. Each has its own message. */
sealed interface PairingError : AppError {
    /** What was typed is not a six-digit code. */
    data object InvalidCode : PairingError

    /** The app may not look for services on the network, so it cannot find the pairing dialog's port. */
    data object LocalNetworkDenied : PairingError

    /** The pairing dialog is not open: nothing is listening for a code. */
    data object DialogClosed : PairingError

    /** The dialog was open and the code did not match. */
    data object WrongCode : PairingError

    /** No code arrived in time, or the exchange did not finish. */
    data object TimedOut : PairingError

    /** Anything else; the details are in the log. */
    data object Failed : PairingError
}
