package th.family.slipledger

/** Tests requiring the developer-owned slip; excluded explicitly from public CI. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class PrivateFixtureTest
