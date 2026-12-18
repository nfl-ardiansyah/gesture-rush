import groovy.json.JsonSlurper

tasks.register("verifyCatalogAssets") {
    group = "verification"
    description = "Validates catalog.json and all 874 bundled WebP card assets for count, integrity, size budgets, and license attribution."

    val assetsDir = layout.projectDirectory.dir("src/main/assets").asFile
    val catalogFile = File(assetsDir, "catalog.json")
    val cardsDir = File(assetsDir, "cards")

    inputs.file(catalogFile)
    inputs.dir(cardsDir).optional()

    doLast {
        if (!catalogFile.exists()) {
            throw GradleException("Missing catalog file: ${catalogFile.absolutePath}")
        }

        @Suppress("UNCHECKED_CAST")
        val root = JsonSlurper().parse(catalogFile) as Map<String, Any?>
        @Suppress("UNCHECKED_CAST")
        val cards = root["cards"] as? List<Map<String, Any?>>
            ?: throw GradleException("catalog.json must contain a 'cards' array.")

        val expectedCategories = setOf(
            "HEALTH_AND_MEDICINE", "JOB", "TRANSPORTATION", "ANIMAL",
            "SPORT_AND_EQUIPMENT", "CRIME_AND_CRIMINALS", "NUMBERS", "COLORS",
            "ALPHABET", "SEASON_AND_WEATHER", "BODY_PARTS", "TOYS",
            "OBJECTS_IN_SCHOOL", "PLACES", "FOODS", "CLOTHES",
            "FAMILY_MEMBERS", "VERB", "HOBBY"
        )
        val expectedDifficulties = setOf("EASY", "MEDIUM", "HARD")

        val errors = mutableListOf<String>()
        val seenIds = mutableSetOf<String>()
        val referencedPaths = mutableSetOf<String>()
        val countsByCatDiff = mutableMapOf<Pair<String, String>, Int>()
        val categoriesSeen = mutableSetOf<String>()

        var totalBytes = 0L
        val maxFileBytes = 60L * 1024L
        val maxTotalBytes = 50L * 1024L * 1024L

        cards.forEachIndexed { idx, card ->
            val id = card["id"]?.toString()?.trim().orEmpty()
            val word = card["word"]?.toString()?.trim().orEmpty()
            val category = card["category"]?.toString()?.trim().orEmpty()
            val difficulty = card["difficulty"]?.toString()?.trim().orEmpty()
            val assetPath = card["assetPath"]?.toString()?.trim().orEmpty()
            val assetType = card["assetType"]?.toString()?.trim().orEmpty()
            val license = card["license"]?.toString()?.trim().orEmpty()
            val attribution = card["attribution"]?.toString()?.trim().orEmpty()

            if (id.isBlank()) errors += "Card #$idx has blank id"
            else if (!seenIds.add(id)) errors += "Duplicate card id: $id"

            if (word.isBlank()) errors += "Card $id has blank word"
            if (category !in expectedCategories) errors += "Card $id has invalid category: $category"
            if (difficulty !in expectedDifficulties) errors += "Card $id has invalid difficulty: $difficulty"
            if (assetType !in setOf("ILLUSTRATION", "PHOTO_FAILOVER")) {
                errors += "Card $id has invalid assetType: $assetType"
            }
            if (license.isBlank()) errors += "Card $id missing license"
            if (attribution.isBlank()) errors += "Card $id missing attribution"

            categoriesSeen += category
            val key = category to difficulty
            countsByCatDiff[key] = (countsByCatDiff[key] ?: 0) + 1

            val assetFile = File(assetsDir, assetPath)
            if (assetPath.isBlank() || !assetFile.exists() || !assetFile.isFile) {
                errors += "Card $id missing asset file: $assetPath"
            } else {
                val normalized = assetFile.canonicalPath
                referencedPaths += normalized
                val size = assetFile.length()
                totalBytes += size
                if (size == 0L) errors += "Card $id asset is empty (0 bytes): $assetPath"
                if (size > maxFileBytes) {
                    errors += "Card $id asset exceeds 60 KB (${size / 1024} KB): $assetPath"
                }
            }
        }

        if (categoriesSeen != expectedCategories) {
            val missing = expectedCategories - categoriesSeen
            errors += "Missing categories in catalog.json: $missing"
        }

        if (cards.size < 874) {
            errors += "Expected at least 874 total cards, found ${cards.size}"
        }

        for (cat in expectedCategories) {
            for (diff in expectedDifficulties) {
                val actual = countsByCatDiff[cat to diff] ?: 0
                if (cat == "ALPHABET") {
                    val expected = if (diff == "HARD") 8 else 9
                    if (actual != expected) {
                        errors += "Category $cat / $diff expected $expected cards, found $actual"
                    }
                } else if (actual < 15) {
                    errors += "Category $cat / $diff expected at least 15 cards, found $actual"
                }
            }
        }

        if (cardsDir.exists()) {
            val actualFiles = cardsDir.walkTopDown().filter { it.isFile && it.extension.lowercase() == "webp" }.toList()
            for (f in actualFiles) {
                if (f.canonicalPath !in referencedPaths) {
                    errors += "Orphan asset file not referenced in catalog.json: ${f.relativeTo(assetsDir)}"
                }
            }
        }

        if (totalBytes > maxTotalBytes) {
            errors += "Total asset size exceeds 50 MB: ${totalBytes / (1024 * 1024)} MB"
        }

        if (errors.isNotEmpty()) {
            val preview = errors.take(25).joinToString("\n  - ")
            throw GradleException("Catalog verification failed with ${errors.size} error(s):\n  - $preview")
        }

        logger.lifecycle(
            "verifyCatalogAssets PASSED: ${cards.size} cards across ${categoriesSeen.size} categories, " +
                "total asset size = ${"%.2f".format(totalBytes / (1024.0 * 1024.0))} MB."
        )
    }
}
