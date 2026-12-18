package com.nopalarip.gesturerush.domain.model

enum class Category(
    val displayName: String,
    val slug: String
) {
    HEALTH_AND_MEDICINE("Health & Medicine", "health_and_medicine"),
    JOB("Job", "job"),
    TRANSPORTATION("Transportation", "transportation"),
    ANIMAL("Animal", "animal"),
    SPORT_AND_EQUIPMENT("Sport & Equipment", "sport_and_equipment"),
    CRIME_AND_CRIMINALS("Crime & Criminals", "crime_and_criminals"),
    NUMBERS("Numbers", "numbers"),
    COLORS("Colors", "colors"),
    ALPHABET("Alphabet", "alphabet"),
    SEASON_AND_WEATHER("Season & Weather", "season_and_weather"),
    BODY_PARTS("Body Parts", "body_parts"),
    TOYS("Toys", "toys"),
    OBJECTS_IN_SCHOOL("Objects in School", "objects_in_school"),
    PLACES("Places", "places"),
    FOODS("Foods", "foods"),
    CLOTHES("Clothes", "clothes"),
    FAMILY_MEMBERS("Family Members", "family_members"),
    VERB("Verb", "verb"),
    HOBBY("Hobby", "hobby")
}
