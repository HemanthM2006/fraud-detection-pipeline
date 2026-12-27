package demo

internal enum class PilotTake(val split: String, val firstReader: String) {
    AB1("tune", "B"), AB2("tune", "A"),
    AB3("heldout", "B"), AB4("heldout", "A");

    fun checkAccess(requested: String?, frozen: Boolean) {
        require(requested == split) { "Wrong split for $name" }
        require(split == "tune" || frozen) { "Keep calls 3 and 4 sealed until settings and scoring are frozen" }
    }
}
