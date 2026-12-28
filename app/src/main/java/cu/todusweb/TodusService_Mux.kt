package cu.todusweb

/**
 * Expone el TcpMux actual del TodusService para que MainActivity lo use.
 * Se accede como TodusService.mux.
 */
object TodusService_Mux {
    @Volatile var current: TcpMux? = null
}
