#!/usr/bin/env python3
"""
Tebak Gaya — Offline 791-Card Catalog, 512x512 WebP Illustration & SFX Generator.

Generates:
  1. app/src/main/assets/catalog.json (791 cards across 18 categories & 3 tiers)
  2. app/src/main/assets/cards/<category_slug>/<card_id>.webp (512x512 WebP q=80)
  3. app/src/main/res/raw/sfx_{tick,correct,timeup,skip}.wav (lightweight offline SFX)

Usage:
  python tools/asset_pipeline/prepare_assets.py
"""

from __future__ import annotations

import json
import math
import os
import struct
import wave
from pathlib import Path
from typing import Dict, List, Tuple

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
ASSETS_DIR = ROOT / "app" / "src" / "main" / "assets"
CARDS_DIR = ASSETS_DIR / "cards"
RAW_DIR = ROOT / "app" / "src" / "main" / "res" / "raw"

FONT_EMOJI_PATH = r"C:\Windows\Fonts\seguiemj.ttf"
FONT_BOLD_PATH = r"C:\Windows\Fonts\segoeuib.ttf"
FONT_REG_PATH = r"C:\Windows\Fonts\segoeui.ttf"

# Category theme palettes: (bg_top, bg_bottom, accent_rgb)
CATEGORY_THEMES: Dict[str, Tuple[Tuple[int, int, int], Tuple[int, int, int], Tuple[int, int, int]]] = {
    "HEALTH_AND_MEDICINE": ((232, 248, 245), (209, 242, 235), (13, 148, 136)),
    "JOB": ((238, 242, 255), (224, 231, 255), (79, 70, 229)),
    "TRANSPORTATION": ((239, 246, 255), (219, 234, 254), (37, 99, 235)),
    "ANIMAL": ((240, 253, 244), (220, 252, 231), (22, 163, 74)),
    "SPORT_AND_EQUIPMENT": ((255, 247, 237), (255, 237, 213), (234, 88, 12)),
    "CRIME_AND_CRIMINALS": ((241, 245, 249), (226, 232, 240), (71, 85, 105)),
    "NUMBERS": ((250, 245, 255), (243, 232, 255), (147, 51, 234)),
    "COLORS": ((253, 242, 248), (252, 231, 243), (219, 39, 119)),
    "ALPHABET": ((254, 252, 232), (254, 249, 195), (202, 138, 4)),
    "SEASON_AND_WEATHER": ((236, 254, 255), (207, 250, 254), (8, 145, 178)),
    "BODY_PARTS": ((255, 241, 242), (255, 228, 230), (225, 29, 72)),
    "TOYS": ((254, 243, 199), (253, 230, 138), (217, 119, 6)),
    "OBJECTS_IN_SCHOOL": ((238, 242, 255), (199, 210, 254), (67, 56, 202)),
    "PLACES": ((236, 253, 245), (167, 243, 208), (5, 150, 105)),
    "FOODS": ((255, 247, 237), (254, 215, 170), (194, 65, 12)),
    "CLOTHES": ((245, 243, 255), (221, 214, 254), (124, 58, 237)),
    "FAMILY_MEMBERS": ((253, 242, 248), (251, 207, 232), (190, 24, 93)),
    "VERB": ((240, 249, 255), (186, 230, 253), (2, 132, 199)),
}

CATEGORY_SLUGS: Dict[str, str] = {k: k.lower() for k in CATEGORY_THEMES}

# Format: category -> difficulty -> list of (word, visual_cue, extra_meta)
# For COLORS: extra_meta is swatch RGB or pattern name
# For NUMBERS: extra_meta is big numeral/symbol
# For ALPHABET: extra_meta is pose hint
CATALOG_DATA: Dict[str, Dict[str, List[Tuple[str, str, str]]]] = {
    "HEALTH_AND_MEDICINE": {
        "EASY": [
            ("Doctor", "👨‍⚕️", ""), ("Nurse", "👩‍⚕️", ""), ("Hospital", "🏥", ""),
            ("Bandage", "🩹", ""), ("Medicine", "💊", ""), ("Toothache", "🦷", ""),
            ("Cough", "😷", ""), ("Fever", "🤒", ""), ("Sneeze", "🤧", ""),
            ("Stomachache", "🤢", ""), ("Ambulance", "🚑", ""), ("Thermometer", "🌡️", ""),
            ("Headache", "🤕", ""), ("Soap", "🧼", ""), ("Toothbrush", "🪥", ""),
            ("Flu", "🤒", ""), ("Sore Throat", "🧣", ""), ("Runny Nose", "🤧", ""),
            ("Plaster", "🩹", ""), ("Wound / Cut", "🩸", ""),
        ],
        "MEDIUM": [
            ("Stethoscope", "🩺", ""), ("Injection", "💉", ""), ("Wheelchair", "♿", ""),
            ("Crutches", "🩼", ""), ("X-Ray", "🩻", ""), ("First Aid Kit", "🧰", ""),
            ("Dentist", "🦷", ""), ("Vitamins", "💊", ""), ("Allergy", "🤧", ""),
            ("Dizzy", "😵", ""), ("Sunburn", "☀️", ""), ("Pharmacy", "🏪", ""),
            ("Eye Drops", "👁️", ""), ("Ice Pack", "🧊", ""), ("Stretcher", "🛏️", ""),
            ("Bruised", "🟣", ""), ("Stuffy / Blocked Nose", "👃", ""), ("Diarrhea", "🚽", ""),
            ("Tablets / Pills", "💊", ""), ("Cough Syrup", "🧴", ""),
        ],
        "HARD": [
            ("Surgeon", "🩺", ""), ("Heartbeat", "💓", ""), ("Blood Pressure", "🩸", ""),
            ("Microscope", "🔬", ""), ("Vaccination", "💉", ""), ("Physical Therapy", "🤸", ""),
            ("Insomnia", "🌙", ""), ("Dehydration", "💧", ""), ("Concussion", "🤕", ""),
            ("Quarantine", "🏠", ""), ("Prescription", "📋", ""), ("Chiropractor", "🦴", ""),
            ("CPR", "❤️", ""), ("Anesthesia", "😴", ""), ("Optometrist", "👓", ""),
            ("Antibiotics", "💊", ""), ("Paracetamol", "🧪", ""), ("Nasal Spray", "🧴", ""),
        ],
    },
    "JOB": {
        "EASY": [
            ("Teacher", "👩‍🏫", ""), ("Chef", "👨‍🍳", ""), ("Police Officer", "👮", ""),
            ("Firefighter", "👨‍🚒", ""), ("Farmer", "👨‍🌾", ""), ("Pilot", "👨‍✈️", ""),
            ("Singer", "🎤", ""), ("Painter", "🎨", ""), ("Driver", "🚌", ""),
            ("Baker", "🥖", ""), ("Dancer", "💃", ""), ("Fisherman", "🎣", ""),
            ("Cleaner", "🧹", ""), ("Waiter", "🍽️", ""), ("Builder", "👷", ""),
        ],
        "MEDIUM": [
            ("Astronaut", "👨‍🚀", ""), ("Mechanic", "🔧", ""), ("Photographer", "📷", ""),
            ("Scientist", "🔬", ""), ("Magician", "🎩", ""), ("Librarian", "📚", ""),
            ("Carpenter", "🪚", ""), ("Plumber", "🪠", ""), ("Electrician", "⚡", ""),
            ("Veterinarian", "🐾", ""), ("Barber", "💈", ""), ("Lifeguard", "🛟", ""),
            ("Postman", "📬", ""), ("Tailor", "🧵", ""), ("Gardener", "🌻", ""),
        ],
        "HARD": [
            ("Architect", "📐", ""), ("Archaeologist", "🏺", ""), ("Journalist", "📰", ""),
            ("Conductor", "🎼", ""), ("Stunt Double", "🎬", ""), ("Translator", "🌐", ""),
            ("Sculptor", "🗿", ""), ("Meteorologist", "🌦️", ""), ("Flight Attendant", "✈️", ""),
            ("Zookeeper", "🦁", ""), ("Blacksmith", "🔨", ""), ("News Anchor", "📺", ""),
            ("Choreographer", "🕺", ""), ("Paleontologist", "🦕", ""), ("Watchmaker", "⌚", ""),
        ],
    },
    "TRANSPORTATION": {
        "EASY": [
            ("Car", "🚗", ""), ("Bus", "🚌", ""), ("Bicycle", "🚲", ""),
            ("Train", "🚂", ""), ("Airplane", "✈️", ""), ("Boat", "⛵", ""),
            ("Truck", "🚚", ""), ("Motorcycle", "🏍️", ""), ("Taxi", "🚕", ""),
            ("Ship", "🚢", ""), ("Helicopter", "🚁", ""), ("Scooter", "🛴", ""),
            ("Rocket", "🚀", ""), ("Fire Truck", "🚒", ""), ("Police Car", "🚓", ""),
        ],
        "MEDIUM": [
            ("Submarine", "🚤", ""), ("Hot Air Balloon", "🎈", ""), ("Skateboard", "🛹", ""),
            ("Subway", "🚇", ""), ("Tractor", "🚜", ""), ("Canoe", "🛶", ""),
            ("Ferry", "⛴️", ""), ("Cable Car", "🚡", ""), ("Speedboat", "🛥️", ""),
            ("Roller Skates", "🛼", ""), ("Sled", "🛷", ""), ("Tram", "🚊", ""),
            ("Pickup Truck", "🛻", ""), ("Cruise Ship", "🛳️", ""), ("Jet Ski", "🌊", ""),
        ],
        "HARD": [
            ("Paraglider", "🪂", ""), ("Space Shuttle", "🛸", ""), ("Rickshaw", "🛺", ""),
            ("Hovercraft", "🚤", ""), ("Hang Glider", "🪁", ""), ("Dog Sled", "🐕", ""),
            ("Monorail", "🚝", ""), ("Gondola", "🚣", ""), ("Bulldozer", "🚧", ""),
            ("Forklift", "📦", ""), ("Unicycle", "🎪", ""), ("Catamaran", "⛵", ""),
            ("Blimp", "🎈", ""), ("Snowmobile", "❄️", ""), ("Segway", "🛴", ""),
        ],
    },
    "ANIMAL": {
        "EASY": [
            ("Dog", "🐶", ""), ("Cat", "🐱", ""), ("Bird", "🐦", ""),
            ("Fish", "🐟", ""), ("Elephant", "🐘", ""), ("Monkey", "🐒", ""),
            ("Frog", "🐸", ""), ("Rabbit", "🐰", ""), ("Lion", "🦁", ""),
            ("Cow", "🐄", ""), ("Duck", "🦆", ""), ("Snake", "🐍", ""),
            ("Bear", "🐻", ""), ("Butterfly", "🦋", ""), ("Chicken", "🐔", ""),
        ],
        "MEDIUM": [
            ("Kangaroo", "🦘", ""), ("Penguin", "🐧", ""), ("Giraffe", "🦒", ""),
            ("Shark", "🦈", ""), ("Octopus", "🐙", ""), ("Crocodile", "🐊", ""),
            ("Owl", "🦉", ""), ("Dolphin", "🐬", ""), ("Turtle", "🐢", ""),
            ("Spider", "🕷️", ""), ("Crab", "🦀", ""), ("Eagle", "🦅", ""),
            ("Camel", "🐪", ""), ("Gorilla", "🦍", ""), ("Squirrel", "🐿️", ""),
        ],
        "HARD": [
            ("Chameleon", "🦎", ""), ("Flamingo", "🦩", ""), ("Sloth", "🦥", ""),
            ("Peacock", "🦚", ""), ("Jellyfish", "🪼", ""), ("Hedgehog", "🦔", ""),
            ("Scorpion", "🦂", ""), ("Platypus", "🦫", ""), ("Lobster", "🦞", ""),
            ("Hummingbird", "🐦", ""), ("Meerkat", "🦦", ""), ("Praying Mantis", "🦗", ""),
            ("Narwhal", "🐋", ""), ("Armadillo", "🦔", ""), ("Ostrich", "🦤", ""),
        ],
    },
    "SPORT_AND_EQUIPMENT": {
        "EASY": [
            ("Soccer", "⚽", ""), ("Basketball", "🏀", ""), ("Swimming", "🏊", ""),
            ("Running", "🏃", ""), ("Tennis", "🎾", ""), ("Jump Rope", "🪢", ""),
            ("Baseball", "⚾", ""), ("Bowling", "🎳", ""), ("Cycling", "🚴", ""),
            ("Boxing", "🥊", ""), ("Volleyball", "🏐", ""), ("Fishing", "🎣", ""),
            ("Golf", "⛳", ""), ("Whistle", "📣", ""), ("Trophy", "🏆", ""),
            ("Football", "🏈", ""), ("Ball", "🏀", ""), ("Net", "🥅", ""),
            ("Bat", "🏏", ""), ("Gloves", "🥊", ""),
        ],
        "MEDIUM": [
            ("Badminton", "🏸", ""), ("Table Tennis", "🏓", ""), ("Archery", "🏹", ""),
            ("Skiing", "⛷️", ""), ("Surfing", "🏄", ""), ("Karate", "🥋", ""),
            ("Gymnastics", "🤸", ""), ("Weightlifting", "🏋️", ""), ("Ice Skating", "⛸️", ""),
            ("Skateboarding", "🛹", ""), ("Hockey", "🏒", ""), ("Diving", "🤿", ""),
            ("Helmet", "🪖", ""), ("Stopwatch", "⏱️", ""), ("Medal", "🥇", ""),
            ("Netball", "🏐", ""), ("Rugby", "🏉", ""), ("Cricket", "🏏", ""),
            ("Racket", "🎾", ""), ("Stick", "🏑", ""), ("Goggles", "🥽", ""),
        ],
        "HARD": [
            ("Fencing", "🤺", ""), ("Rock Climbing", "🧗", ""), ("Kayaking", "🛶", ""),
            ("Javelin Throw", "🎯", ""), ("Pole Vault", "🏃", ""), ("Relay Race", "🏁", ""),
            ("Synchronized Swimming", "🏊", ""), ("Curling", "🥌", ""), ("Lacrosse", "🥍", ""),
            ("Hurdles", "🚧", ""), ("Snowboarding", "🏂", ""), ("Tug of War", "🪢", ""),
            ("Goalkeeper", "🧤", ""), ("Penalty Kick", "⚽", ""), ("Photo Finish", "📸", ""),
            ("Club", "🏌️", ""), ("Shuttlecock", "🏸", ""), ("Wetsuit", "🤿", ""),
            ("Board", "🏄", ""),
        ],
    },
    "CRIME_AND_CRIMINALS": {
        "EASY": [
            ("Thief", "🦝", ""), ("Police", "👮", ""), ("Handcuffs", "⛓️", ""),
            ("Jail", "🏢", ""), ("Clue", "🔍", ""), ("Alarm", "🚨", ""),
            ("Mask", "🎭", ""), ("Flashlight", "🔦", ""), ("Whistle", "📣", ""),
            ("Badge", "🛡️", ""), ("Footprints", "👣", ""), ("Escape", "🏃", ""),
            ("Lock", "🔒", ""), ("Key", "🔑", ""), ("Guard", "💂", ""),
            ("Shoplifter", "🛍️", ""), ("Vandal", "🎨", ""), ("Bank Robber", "🏦", ""),
        ],
        "MEDIUM": [
            ("Detective", "🕵️", ""), ("Fingerprint", "👆", ""), ("Suspect", "🤔", ""),
            ("Witness", "👀", ""), ("Burglar", "💰", ""), ("Magnifying Glass", "🔎", ""),
            ("Secret Code", "🔐", ""), ("Disguise", "🥸", ""), ("Pickpocket", "👛", ""),
            ("Safecracker", "🏦", ""), ("Chase", "🚓", ""), ("Wanted Poster", "📜", ""),
            ("Spy", "🕶️", ""), ("Trap", "🪤", ""), ("Treasure Map", "🗺️", ""),
            ("Hacker", "💻", ""), ("Joyrider", "🚗", ""), ("Mugger", "🎒", ""),
            ("Forger", "✍️", ""),
        ],
        "HARD": [
            ("Alibi", "⏰", ""), ("Verdict", "⚖️", ""), ("Evidence", "📁", ""),
            ("Forgery", "✍️", ""), ("Accomplice", "🤝", ""), ("Interrogation", "💡", ""),
            ("Judge", "👩‍⚖️", ""), ("Jury", "👥", ""), ("Gavel", "🔨", ""),
            ("Testimony", "🎙️", ""), ("Surveillance", "📹", ""), ("Con Artist", "🃏", ""),
            ("Ransom Note", "✉️", ""), ("Smuggler", "📦", ""), ("Undercover", "🕵️", ""),
            ("Murderer", "🔪", ""), ("Terrorist", "💣", ""), ("Kidnapper", "🚐", ""),
        ],
    },
    "NUMBERS": {
        "EASY": [
            ("One", "1️⃣", "1"), ("Two", "2️⃣", "2"), ("Three", "3️⃣", "3"),
            ("Four", "4️⃣", "4"), ("Five", "5️⃣", "5"), ("Six", "6️⃣", "6"),
            ("Seven", "7️⃣", "7"), ("Eight", "8️⃣", "8"), ("Nine", "9️⃣", "9"),
            ("Ten", "🔟", "10"), ("Eleven", "🔢", "11"), ("Twelve", "🕛", "12"),
            ("Thirteen", "🔢", "13"), ("Fourteen", "🔢", "14"), ("Fifteen", "🔢", "15"),
        ],
        "MEDIUM": [
            ("Zero", "0️⃣", "0"), ("Twenty", "🔢", "20"), ("Fifty", "🔢", "50"),
            ("One Hundred", "💯", "100"), ("First", "🥇", "1st"), ("Second", "🥈", "2nd"),
            ("Third", "🥉", "3rd"), ("Half", "🌗", "1/2"), ("Double", "✌️", "×2"),
            ("Dozen", "🥚", "12"), ("Pair", "👟", "2×"), ("Triple", "3️⃣", "×3"),
            ("Quarter", "🍕", "1/4"), ("Couple", "👫", "2"), ("Odd Number", "🎲", "1,3,5"),
        ],
        "HARD": [
            ("Countdown", "🚀", "3..2..1"), ("Century", "🏛️", "100 yrs"), ("Thousand", "🔢", "1,000"),
            ("Million", "💎", "1M"), ("Infinity", "♾️", "∞"), ("Fraction", "🍰", "a/b"),
            ("Percent", "📊", "%"), ("Average", "⚖️", "AVG"), ("Equation", "🧮", "x+y"),
            ("Multiply", "✖️", "×"), ("Divide", "➗", "÷"), ("Negative", "➖", "-1"),
            ("Decade", "📅", "10 yrs"), ("Millennium", "⏳", "1000y"), ("Symmetry", "🦋", "↔"),
        ],
    },
    "COLORS": {
        "EASY": [
            ("Red", "🍎", "#EF4444"), ("Blue", "🌊", "#3B82F6"), ("Yellow", "🌻", "#FACC15"),
            ("Green", "🍀", "#22C55E"), ("Orange", "🍊", "#F97316"), ("Purple", "🍇", "#A855F7"),
            ("Pink", "🌸", "#EC4899"), ("Black", "🐈‍⬛", "#1F2937"), ("White", "⛄", "#F8FAFC"),
            ("Brown", "🐻", "#92400E"), ("Gray", "🐘", "#9CA3AF"), ("Gold", "👑", "#EAB308"),
            ("Silver", "🪙", "#CBD5E1"), ("Light Blue", "☁️", "#7DD3FC"), ("Dark Green", "🌲", "#166534"),
        ],
        "MEDIUM": [
            ("Rainbow", "🌈", "PATTERN:RAINBOW"), ("Turquoise", "💎", "#14B8A6"), ("Maroon", "🍒", "#881337"),
            ("Navy Blue", "⚓", "#1E3A8A"), ("Beige", "🏜️", "#D6C5A9"), ("Peach", "🍑", "#FDBA74"),
            ("Lime Green", "🍋", "#84CC16"), ("Lavender", "💐", "#C4B5FD"), ("Coral", "🪸", "#FB7185"),
            ("Teal", "🦚", "#0D9488"), ("Cream", "🍦", "#FEF3C7"), ("Magenta", "🌺", "#D946EF"),
            ("Indigo", "🌌", "#4338CA"), ("Bronze", "🥉", "#B45309"), ("Olive", "🫒", "#65A30D"),
        ],
        "HARD": [
            ("Striped", "🦓", "PATTERN:STRIPES"), ("Polka Dot", "🐞", "PATTERN:DOTS"),
            ("Camouflage", "🦎", "PATTERN:CAMO"), ("Checkerboard", "🏁", "PATTERN:CHECKER"),
            ("Gradient", "🌅", "PATTERN:GRADIENT"), ("Neon", "💡", "#39FF14"),
            ("Transparent", "🫧", "PATTERN:TRANSPARENT"), ("Metallic", "🤖", "PATTERN:METALLIC"),
            ("Glitter", "✨", "PATTERN:GLITTER"), ("Tie-Dye", "👕", "PATTERN:RAINBOW"),
            ("Zigzag", "⚡", "PATTERN:ZIGZAG"), ("Plaid", "🧣", "PATTERN:PLAID"),
            ("Crimson", "🌹", "#DC143C"), ("Monochrome", "🐼", "PATTERN:MONO"),
            ("Pastel", "🧁", "PATTERN:PASTEL"),
        ],
    },
    "ALPHABET": {
        "EASY": [
            ("Letter O", "⭕", "O"), ("Letter T", "🙆", "T"), ("Letter X", "🙅", "X"),
            ("Letter Y", "🙌", "Y"), ("Letter L", "📐", "L"), ("Letter V", "✌️", "V"),
            ("Letter I", "🧍", "I"), ("Letter C", "🌙", "C"), ("Letter U", "🧲", "U"),
        ],
        "MEDIUM": [
            ("Letter A", "🔺", "A"), ("Letter H", "🪜", "H"), ("Letter K", "🤸", "K"),
            ("Letter M", "⛰️", "M"), ("Letter N", "⚡", "N"), ("Letter S", "🐍", "S"),
            ("Letter W", "🌊", "W"), ("Letter Z", "💤", "Z"), ("Letter J", "🪝", "J"),
        ],
        "HARD": [
            ("Letter B", "🐝", "B"), ("Letter D", "🚪", "D"), ("Letter E", "🪮", "E"),
            ("Letter F", "🚩", "F"), ("Letter G", "🌀", "G"), ("Letter P", "🅿️", "P"),
            ("Letter Q", "🔎", "Q"), ("Letter R", "🏃", "R"),
        ],
    },
    "SEASON_AND_WEATHER": {
        "EASY": [
            ("Sunny", "☀️", ""), ("Rainy", "🌧️", ""), ("Windy", "💨", ""),
            ("Snowy", "❄️", ""), ("Cloudy", "☁️", ""), ("Hot", "🥵", ""),
            ("Cold", "🥶", ""), ("Rainbow", "🌈", ""), ("Umbrella", "☂️", ""),
            ("Snowman", "⛄", ""), ("Summer", "🏖️", ""), ("Winter", "🧤", ""),
            ("Spring", "🌸", ""), ("Autumn", "🍂", ""), ("Thunder", "⚡", ""),
        ],
        "MEDIUM": [
            ("Lightning", "🌩️", ""), ("Tornado", "🌪️", ""), ("Foggy", "🌫️", ""),
            ("Flood", "🌊", ""), ("Hail", "🧊", ""), ("Breeze", "🍃", ""),
            ("Sunrise", "🌅", ""), ("Sunset", "🌇", ""), ("Puddle", "💧", ""),
            ("Frost", "🥶", ""), ("Drizzle", "🌦️", ""), ("Storm", "⛈️", ""),
            ("Shivering", "🧥", ""), ("Sweating", "😓", ""), ("Forecast", "📺", ""),
        ],
        "HARD": [
            ("Blizzard", "🌨️", ""), ("Hurricane", "🌀", ""), ("Drought", "🏜️", ""),
            ("Avalanche", "🏔️", ""), ("Monsoon", "🌧️", ""), ("Heatwave", "🔥", ""),
            ("Tsunami", "🌊", ""), ("Earthquake", "🫨", ""), ("Humidity", "💦", ""),
            ("Eclipse", "🌑", ""), ("Northern Lights", "🌌", ""), ("Sandstorm", "🐪", ""),
            ("Dewdrop", "🌱", ""), ("Climate Change", "🌍", ""), ("Barometer", "🧭", ""),
        ],
    },
    "BODY_PARTS": {
        "EASY": [
            ("Head", "🗣️", ""), ("Eyes", "👀", ""), ("Nose", "👃", ""),
            ("Mouth", "👄", ""), ("Ears", "👂", ""), ("Hand", "✋", ""),
            ("Foot", "🦶", ""), ("Leg", "🦵", ""), ("Arm", "💪", ""),
            ("Finger", "☝️", ""), ("Hair", "💇", ""), ("Teeth", "🦷", ""),
            ("Tongue", "👅", ""), ("Stomach", "🤰", ""), ("Back", "🧍", ""),
        ],
        "MEDIUM": [
            ("Knee", "🦵", ""), ("Elbow", "💪", ""), ("Shoulder", "🤷", ""),
            ("Neck", "🧣", ""), ("Chin", "🧔", ""), ("Eyebrow", "🤨", ""),
            ("Eyelash", "👁️", ""), ("Wrist", "⌚", ""), ("Ankle", "🧦", ""),
            ("Thumb", "👍", ""), ("Cheek", "😊", ""), ("Forehead", "🤦", ""),
            ("Fingernail", "💅", ""), ("Heel", "👠", ""), ("Waist", "👖", ""),
        ],
        "HARD": [
            ("Brain", "🧠", ""), ("Heart", "🫀", ""), ("Lungs", "🫁", ""),
            ("Skeleton", "🦴", ""), ("Ribcage", "🩻", ""), ("Spine", "🧘", ""),
            ("Knuckle", "👊", ""), ("Collarbone", "👔", ""), ("Adam's Apple", "🗣️", ""),
            ("Dimple", "😄", ""), ("Pulse", "💓", ""), ("Goosebumps", "🥶", ""),
            ("Jaw", "😬", ""), ("Palm", "🖐️", ""), ("Sole", "👣", ""),
        ],
    },
    "TOYS": {
        "EASY": [
            ("Ball", "⚽", ""), ("Doll", "🪆", ""), ("Teddy Bear", "🧸", ""),
            ("Toy Car", "🚗", ""), ("Kite", "🪁", ""), ("Balloon", "🎈", ""),
            ("Blocks", "🧱", ""), ("Puzzle", "🧩", ""), ("Yo-Yo", "🪀", ""),
            ("Robot", "🤖", ""), ("Drum", "🥁", ""), ("Slide", "🛝", ""),
            ("Swing", "🎠", ""), ("Bubbles", "🫧", ""), ("Dinosaur Toy", "🦖", ""),
        ],
        "MEDIUM": [
            ("Rubik's Cube", "🧊", ""), ("Spinning Top", "🌀", ""), ("Hula Hoop", "⭕", ""),
            ("Frisbee", "🥏", ""), ("Water Gun", "🔫", ""), ("Action Figure", "🦸", ""),
            ("Board Game", "🎲", ""), ("Playing Cards", "🃏", ""), ("Chess", "♟️", ""),
            ("Puppet", "🧦", ""), ("Slime", "🟢", ""), ("Marbles", "🔮", ""),
            ("Trampoline", "🤸", ""), ("Rocking Horse", "🐴", ""), ("Remote Car", "🎮", ""),
        ],
        "HARD": [
            ("Origami", "🦢", ""), ("Kaleidoscope", "🔭", ""), ("Dominoes", "🁣", ""),
            ("Jack-in-the-Box", "🎁", ""), ("Pogo Stick", "🦘", ""), ("Boomerang", "🪃", ""),
            ("Pinwheel", "🌬️", ""), ("Model Train", "🚂", ""), ("Juggling Balls", "🤹", ""),
            ("Drone", "🛸", ""), ("VR Headset", "🥽", ""), ("Foosball", "⚽", ""),
            ("Claw Machine", "🕹️", ""), ("Snow Globe", "🔮", ""), ("Escape Puzzle", "🔐", ""),
        ],
    },
    "OBJECTS_IN_SCHOOL": {
        "EASY": [
            ("Pencil", "✏️", ""), ("Book", "📖", ""), ("Eraser", "🧽", ""),
            ("Ruler", "📏", ""), ("Backpack", "🎒", ""), ("Chair", "🪑", ""),
            ("Desk", "🪵", ""), ("Scissors", "✂️", ""), ("Glue", "🧴", ""),
            ("Crayon", "🖍️", ""), ("Paper", "📄", ""), ("Clock", "🕒", ""),
            ("Bell", "🔔", ""), ("Blackboard", "🧑‍🏫", ""), ("Lunchbox", "🍱", ""),
        ],
        "MEDIUM": [
            ("Sharpener", "✏️", ""), ("Notebook", "📓", ""), ("Calculator", "🧮", ""),
            ("Globe", "🌍", ""), ("Dictionary", "📚", ""), ("Highlighter", "🖍️", ""),
            ("Stapler", "📎", ""), ("Paperclip", "📎", ""), ("Compass", "🧭", ""),
            ("Paintbrush", "🖌️", ""), ("Folder", "📁", ""), ("Whiteboard", "📋", ""),
            ("Locker", "🔐", ""), ("Chalk", "⬜", ""), ("Calendar", "📅", ""),
        ],
        "HARD": [
            ("Microscope", "🔬", ""), ("Projector", "📽️", ""), ("Protractor", "📐", ""),
            ("Test Tube", "🧪", ""), ("Periodic Table", "⚛️", ""), ("Report Card", "📝", ""),
            ("Diploma", "🎓", ""), ("Clipboard", "📋", ""), ("Thumbtack", "📌", ""),
            ("Telescope", "🔭", ""), ("Magnifying Glass", "🔍", ""), ("Abacus", "🧮", ""),
            ("Podium", "🎤", ""), ("Flashcards", "🗂️", ""), ("Hourglass", "⏳", ""),
        ],
    },
    "PLACES": {
        "EASY": [
            ("Home", "🏠", ""), ("School", "🏫", ""), ("Park", "🌳", ""),
            ("Beach", "🏖️", ""), ("Zoo", "🦁", ""), ("Hospital", "🏥", ""),
            ("Farm", "🚜", ""), ("Store", "🏪", ""), ("Kitchen", "🍳", ""),
            ("Bedroom", "🛏️", ""), ("Playground", "🛝", ""), ("Forest", "🌲", ""),
            ("Mountain", "⛰️", ""), ("River", "🏞️", ""), ("Swimming Pool", "🏊", ""),
        ],
        "MEDIUM": [
            ("Library", "📚", ""), ("Airport", "✈️", ""), ("Restaurant", "🍽️", ""),
            ("Cinema", "🎬", ""), ("Museum", "🏛️", ""), ("Supermarket", "🛒", ""),
            ("Bakery", "🥐", ""), ("Train Station", "🚉", ""), ("Post Office", "📮", ""),
            ("Hotel", "🏨", ""), ("Castle", "🏰", ""), ("Desert", "🏜️", ""),
            ("Island", "🏝️", ""), ("Bridge", "🌉", ""), ("Stadium", "🏟️", ""),
        ],
        "HARD": [
            ("Observatory", "🔭", ""), ("Aquarium", "🐠", ""), ("Volcano", "🌋", ""),
            ("Lighthouse", "🚨", ""), ("Amusement Park", "🎡", ""), ("Harbor", "⚓", ""),
            ("Waterfall", "🌊", ""), ("Cave", "🦇", ""), ("Greenhouse", "🪴", ""),
            ("Courtroom", "⚖️", ""), ("Factory", "🏭", ""), ("Space Station", "🛰️", ""),
            ("Glacier", "🧊", ""), ("Canyon", "🏜️", ""), ("Cathedral", "⛪", ""),
        ],
    },
    "FOODS": {
        "EASY": [
            ("Apple", "🍎", ""), ("Banana", "🍌", ""), ("Pizza", "🍕", ""),
            ("Burger", "🍔", ""), ("Ice Cream", "🍦", ""), ("Cake", "🎂", ""),
            ("Bread", "🍞", ""), ("Egg", "🥚", ""), ("Milk", "🥛", ""),
            ("Rice", "🍚", ""), ("Noodles", "🍜", ""), ("Cookie", "🍪", ""),
            ("Orange", "🍊", ""), ("Watermelon", "🍉", ""), ("Cheese", "🧀", ""),
        ],
        "MEDIUM": [
            ("Spaghetti", "🍝", ""), ("Sandwich", "🥪", ""), ("Popcorn", "🍿", ""),
            ("Pancake", "🥞", ""), ("Donut", "🍩", ""), ("French Fries", "🍟", ""),
            ("Soup", "🍲", ""), ("Salad", "🥗", ""), ("Hot Dog", "🌭", ""),
            ("Taco", "🌮", ""), ("Sushi", "🍣", ""), ("Pineapple", "🍍", ""),
            ("Strawberry", "🍓", ""), ("Corn", "🌽", ""), ("Honey", "🍯", ""),
        ],
        "HARD": [
            ("Croissant", "🥐", ""), ("Avocado", "🥑", ""), ("Dumpling", "🥟", ""),
            ("Burrito", "🌯", ""), ("Waffle", "🧇", ""), ("Pretzel", "🥨", ""),
            ("Chili Pepper", "🌶️", ""), ("Garlic", "🧄", ""), ("Broccoli", "🥦", ""),
            ("Barbecue", "🍖", ""), ("Smoothie", "🥤", ""), ("Fondue", "🫕", ""),
            ("Cinnamon Roll", "🍥", ""), ("Oyster", "🦪", ""), ("Artichoke", "🥬", ""),
        ],
    },
    "CLOTHES": {
        "EASY": [
            ("Shirt", "👕", ""), ("Pants", "👖", ""), ("Shoes", "👟", ""),
            ("Hat", "🧢", ""), ("Socks", "🧦", ""), ("Dress", "👗", ""),
            ("Jacket", "🧥", ""), ("Glasses", "👓", ""), ("Shorts", "🩳", ""),
            ("Boots", "🥾", ""), ("Skirt", "👗", ""), ("Gloves", "🧤", ""),
            ("Scarf", "🧣", ""), ("Belt", "🪢", ""), ("Pajamas", "🛌", ""),
        ],
        "MEDIUM": [
            ("Sweater", "🧶", ""), ("Raincoat", "🌧️", ""), ("Swimsuit", "🩱", ""),
            ("Sunglasses", "🕶️", ""), ("Tie", "👔", ""), ("Backpack", "🎒", ""),
            ("Slippers", "🩴", ""), ("Apron", "👨‍🍳", ""), ("Uniform", "🎒", ""),
            ("Hoodie", "🧥", ""), ("Sandals", "👡", ""), ("Crown", "👑", ""),
            ("Mittens", "🧤", ""), ("Watch", "⌚", ""), ("Zipper", "🤐", ""),
        ],
        "HARD": [
            ("Tuxedo", "🤵", ""), ("Bow Tie", "🎀", ""), ("Overalls", "👖", ""),
            ("Kimono", "👘", ""), ("High Heels", "👠", ""), ("Suspenders", "👔", ""),
            ("Beanie", "🧶", ""), ("Trench Coat", "🕵️", ""), ("Turban", "👳", ""),
            ("Ballet Shoes", "🩰", ""), ("Life Jacket", "🦺", ""), ("Ear Muffs", "🎧", ""),
            ("Pocket Square", "🤵", ""), ("Cufflinks", "💎", ""), ("Wetsuit", "🤿", ""),
        ],
    },
    "FAMILY_MEMBERS": {
        "EASY": [
            ("Mother", "👩", ""), ("Father", "👨", ""), ("Baby", "👶", ""),
            ("Brother", "👦", ""), ("Sister", "👧", ""), ("Grandmother", "👵", ""),
            ("Grandfather", "👴", ""), ("Family", "👨‍👩‍👧‍👦", ""), ("Son", "👦", ""),
            ("Daughter", "👧", ""), ("Parents", "👫", ""), ("Pet", "🐶", ""),
            ("Big Brother", "🧑", ""), ("Little Sister", "👧", ""), ("Twins", "👯", ""),
        ],
        "MEDIUM": [
            ("Uncle", "👨", ""), ("Aunt", "👩", ""), ("Cousin", "🧑‍🤝‍🧑", ""),
            ("Husband", "🤵", ""), ("Wife", "👰", ""), ("Nephew", "👦", ""),
            ("Niece", "👧", ""), ("Grandson", "👦", ""), ("Granddaughter", "👧", ""),
            ("Grandparents", "👴", ""), ("Teenager", "🧑", ""), ("Toddler", "🧒", ""),
            ("Relatives", "👥", ""), ("Neighbor", "🏡", ""), ("Godmother", "✨", ""),
        ],
        "HARD": [
            ("Mother-in-Law", "👩", ""), ("Father-in-Law", "👨", ""), ("Stepbrother", "👦", ""),
            ("Stepsister", "👧", ""), ("Great-Grandma", "👵", ""), ("Ancestor", "🌳", ""),
            ("Descendant", "🌱", ""), ("Only Child", "🧍", ""), ("Middle Child", "↔️", ""),
            ("Triplets", "👶", ""), ("Fiance", "💍", ""), ("Newlyweds", "💒", ""),
            ("Guardian", "🛡️", ""), ("Sibling Rivalry", "🤼", ""), ("Family Reunion", "🎉", ""),
        ],
    },
    "VERB": {
        "EASY": [
            ("Jump", "🦘", ""), ("Run", "🏃", ""), ("Eat", "🍽️", ""),
            ("Sleep", "😴", ""), ("Drink", "🥤", ""), ("Dance", "💃", ""),
            ("Sing", "🎤", ""), ("Swim", "🏊", ""), ("Cry", "😢", ""),
            ("Laugh", "😂", ""), ("Clap", "👏", ""), ("Wave", "👋", ""),
            ("Read", "📖", ""), ("Write", "✍️", ""), ("Kick", "⚽", ""),
        ],
        "MEDIUM": [
            ("Cook", "🍳", ""), ("Climb", "🧗", ""), ("Juggle", "🤹", ""),
            ("Whisper", "🤫", ""), ("Yawn", "🥱", ""), ("Sneeze", "🤧", ""),
            ("Sweep", "🧹", ""), ("Paint", "🎨", ""), ("Drive", "🚗", ""),
            ("Dig", "🪏", ""), ("Stretch", "🧘", ""), ("Sneak", "🥷", ""),
            ("Catch", "🧤", ""), ("Throw", "⚾", ""), ("Skate", "⛸️", ""),
        ],
        "HARD": [
            ("Procrastinate", "⏳", ""), ("Eavesdrop", "👂", ""), ("Daydream", "💭", ""),
            ("Negotiate", "🤝", ""), ("Improvise", "🎭", ""), ("Meditate", "🧘", ""),
            ("Hibernate", "🐻", ""), ("Investigate", "🔍", ""), ("Celebrate", "🎉", ""),
            ("Apologize", "🙇", ""), ("Hesitate", "🤔", ""), ("Balance", "⚖️", ""),
            ("Evaporate", "💨", ""), ("Teleport", "✨", ""), ("Photobomb", "📸", ""),
        ],
    },
}


def hex_to_rgb(h: str) -> Tuple[int, int, int]:
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def draw_vertical_gradient(img: Image.Image, top: Tuple[int, int, int], bottom: Tuple[int, int, int]) -> None:
    draw = ImageDraw.Draw(img)
    w, h = img.size
    for y in range(h):
        ratio = y / max(1, h - 1)
        r = int(top[0] + (bottom[0] - top[0]) * ratio)
        g = int(top[1] + (bottom[1] - top[1]) * ratio)
        b = int(top[2] + (bottom[2] - top[2]) * ratio)
        draw.line([(0, y), (w, y)], fill=(r, g, b))


def draw_color_pattern(draw: ImageDraw.ImageDraw, box: Tuple[int, int, int, int], spec: str) -> None:
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    if not spec.startswith("PATTERN:"):
        rgb = hex_to_rgb(spec)
        draw.rounded_rectangle(box, radius=44, fill=rgb, outline=(30, 41, 59), width=6)
        return

    pat = spec.split(":", 1)[1]
    draw.rounded_rectangle(box, radius=44, fill=(248, 250, 252), outline=(30, 41, 59), width=6)

    if pat == "RAINBOW":
        colors = [(239, 68, 68), (249, 115, 22), (250, 204, 21), (34, 197, 94), (59, 130, 246), (168, 85, 247)]
        band = h // len(colors)
        for i, c in enumerate(colors):
            draw.rectangle([x0 + 10, y0 + 10 + i * band, x1 - 10, min(y1 - 10, y0 + 10 + (i + 1) * band)], fill=c)
    elif pat == "STRIPES":
        for i in range(0, w - 20, 36):
            c = (30, 41, 59) if (i // 36) % 2 == 0 else (248, 250, 252)
            draw.rectangle([x0 + 10 + i, y0 + 10, min(x1 - 10, x0 + 10 + i + 36), y1 - 10], fill=c)
    elif pat == "DOTS":
        draw.rounded_rectangle(box, radius=44, fill=(239, 68, 68), outline=(30, 41, 59), width=6)
        for gy in range(y0 + 36, y1 - 24, 60):
            for gx in range(x0 + 36, x1 - 24, 60):
                draw.ellipse([gx - 16, gy - 16, gx + 16, gy + 16], fill=(255, 255, 255))
    elif pat == "CAMO":
        draw.rounded_rectangle(box, radius=44, fill=(101, 130, 82), outline=(30, 41, 59), width=6)
        blobs = [
            ((x0 + 30, y0 + 30, x0 + 160, y0 + 130), (63, 98, 18)),
            ((x0 + 140, y0 + 90, x1 - 30, y1 - 70), (120, 85, 55)),
            ((x0 + 50, y0 + 140, x0 + 210, y1 - 25), (45, 55, 40)),
        ]
        for b_box, col in blobs:
            draw.ellipse(b_box, fill=col)
    elif pat == "CHECKER":
        step = 48
        for row, gy in enumerate(range(y0 + 12, y1 - 12, step)):
            for col_i, gx in enumerate(range(x0 + 12, x1 - 12, step)):
                c = (15, 23, 42) if (row + col_i) % 2 == 0 else (255, 255, 255)
                draw.rectangle([gx, gy, min(x1 - 12, gx + step), min(y1 - 12, gy + step)], fill=c)
    elif pat == "GRADIENT":
        for i in range(h - 20):
            t = i / max(1, h - 20)
            c = (int(249 * (1 - t) + 99 * t), int(115 * (1 - t) + 102 * t), int(22 * (1 - t) + 241 * t))
            draw.line([(x0 + 10, y0 + 10 + i), (x1 - 10, y0 + 10 + i)], fill=c)
    elif pat == "TRANSPARENT":
        step = 32
        for row, gy in enumerate(range(y0 + 12, y1 - 12, step)):
            for col_i, gx in enumerate(range(x0 + 12, x1 - 12, step)):
                c = (203, 213, 225) if (row + col_i) % 2 == 0 else (255, 255, 255)
                draw.rectangle([gx, gy, min(x1 - 12, gx + step), min(y1 - 12, gy + step)], fill=c)
        draw.ellipse([x0 + 80, y0 + 40, x1 - 80, y1 - 40], outline=(56, 189, 248), width=8)
    elif pat == "METALLIC":
        for i in range(w - 20):
            v = int(160 + 75 * math.sin(i * 0.05))
            draw.line([(x0 + 10 + i, y0 + 10), (x0 + 10 + i, y1 - 10)], fill=(v, v + 5, min(255, v + 12)))
    elif pat == "GLITTER":
        draw.rounded_rectangle(box, radius=44, fill=(88, 28, 135), outline=(30, 41, 59), width=6)
        for i in range(22):
            gx = x0 + 30 + ((i * 53) % max(1, w - 60))
            gy = y0 + 30 + ((i * 37) % max(1, h - 60))
            draw.polygon([(gx, gy - 12), (gx + 4, gy - 4), (gx + 12, gy), (gx + 4, gy + 4),
                          (gx, gy + 12), (gx - 4, gy + 4), (gx - 12, gy), (gx - 4, gy - 4)],
                         fill=(253, 224, 71))
    elif pat == "ZIGZAG":
        draw.rounded_rectangle(box, radius=44, fill=(254, 249, 195), outline=(30, 41, 59), width=6)
        for row in range(y0 + 50, y1 - 30, 64):
            pts = []
            for idx, gx in enumerate(range(x0 + 20, x1 - 10, 40)):
                pts.append((gx, row + (-18 if idx % 2 == 0 else 18)))
            draw.line(pts, fill=(234, 88, 12), width=10)
    elif pat == "PLAID":
        draw.rounded_rectangle(box, radius=44, fill=(185, 28, 28), outline=(30, 41, 59), width=6)
        for gx in range(x0 + 40, x1 - 20, 70):
            draw.rectangle([gx, y0 + 10, gx + 20, y1 - 10], fill=(22, 101, 52))
        for gy in range(y0 + 40, y1 - 20, 70):
            draw.rectangle([x0 + 10, gy, x1 - 10, gy + 20], fill=(30, 58, 138))
    elif pat == "MONO":
        draw.rectangle([x0 + 10, y0 + 10, (x0 + x1) // 2, y1 - 10], fill=(15, 23, 42))
        draw.rectangle([(x0 + x1) // 2, y0 + 10, x1 - 10, y1 - 10], fill=(248, 250, 252))
    elif pat == "PASTEL":
        pastels = [(254, 205, 211), (254, 240, 138), (187, 247, 208), (191, 219, 254), (233, 213, 255)]
        bw = (w - 20) // len(pastels)
        for i, c in enumerate(pastels):
            draw.rectangle([x0 + 10 + i * bw, y0 + 10, min(x1 - 10, x0 + 10 + (i + 1) * bw), y1 - 10], fill=c)

    draw.rounded_rectangle(box, radius=44, outline=(30, 41, 59), width=6)


def draw_stick_pose(draw: ImageDraw.ImageDraw, letter: str, cx: int, cy: int, accent: Tuple[int, int, int]) -> None:
    """Draw a minimal stick-figure pose cue next to an Alphabet letter."""
    # Head
    draw.ellipse([cx - 18, cy - 88, cx + 18, cy - 52], outline=accent, width=7)
    # Torso
    draw.line([(cx, cy - 52), (cx, cy + 16)], fill=accent, width=8)
    # Arms varied by letter shape group
    if letter in ("T", "H", "E", "F"):
        draw.line([(cx - 55, cy - 30), (cx + 55, cy - 30)], fill=accent, width=8)
    elif letter in ("Y", "V", "U", "W"):
        draw.line([(cx, cy - 30), (cx - 48, cy - 78)], fill=accent, width=8)
        draw.line([(cx, cy - 30), (cx + 48, cy - 78)], fill=accent, width=8)
    elif letter in ("O", "C", "G", "Q"):
        draw.arc([cx - 52, cy - 82, cx + 52, cy + 10], start=180, end=360, fill=accent, width=8)
    elif letter in ("X", "K", "M", "N"):
        draw.line([(cx - 46, cy - 68), (cx + 46, cy - 12)], fill=accent, width=8)
        draw.line([(cx + 46, cy - 68), (cx - 46, cy - 12)], fill=accent, width=8)
    else:
        draw.line([(cx, cy - 30), (cx - 42, cy - 60)], fill=accent, width=8)
        draw.line([(cx, cy - 30), (cx + 46, cy - 10)], fill=accent, width=8)
    # Legs
    if letter in ("I", "L", "J"):
        draw.line([(cx, cy + 16), (cx - 10, cy + 84)], fill=accent, width=8)
        draw.line([(cx, cy + 16), (cx + 45, cy + 84)], fill=accent, width=8)
    else:
        draw.line([(cx, cy + 16), (cx - 34, cy + 84)], fill=accent, width=8)
        draw.line([(cx, cy + 16), (cx + 34, cy + 84)], fill=accent, width=8)


def render_card_image(
    category: str,
    difficulty: str,
    word: str,
    emoji: str,
    extra: str,
    out_path: Path,
    fonts: dict,
) -> None:
    size = 512
    img = Image.new("RGB", (size, size), (255, 255, 255))
    top, bottom, accent = CATEGORY_THEMES[category]
    draw_vertical_gradient(img, top, bottom)
    draw = ImageDraw.Draw(img)

    # Outer soft border
    draw.rounded_rectangle([14, 14, size - 14, size - 14], radius=48, outline=accent, width=6)

    # Central elevated white circle / stage
    if category == "COLORS" and extra:
        # Large color swatch + iconic object badge in bottom-right
        draw_color_pattern(draw, (66, 76, 446, 356), extra)
        draw.ellipse([326, 260, 466, 400], fill=(255, 255, 255), outline=accent, width=6)
        draw.text((396, 330), emoji, font=fonts["emoji_med"], anchor="mm", embedded_color=True)
        # Hint label at bottom
        draw.rounded_rectangle([120, 412, 392, 468], radius=24, fill=(255, 255, 255), outline=accent, width=3)
        draw.text((256, 440), "MIME THE COLOR", font=fonts["label"], fill=accent, anchor="mm")
    elif category == "ALPHABET":
        # Big letter on left, body-pose stick figure on right
        draw.rounded_rectangle([46, 86, 296, 400], radius=40, fill=(255, 255, 255), outline=accent, width=5)
        draw.text((171, 243), extra, font=fonts["huge"], fill=accent, anchor="mm")
        draw.rounded_rectangle([316, 86, 466, 400], radius=40, fill=(255, 255, 255), outline=accent, width=5)
        draw_stick_pose(draw, extra, 391, 248, accent)
        draw.rounded_rectangle([116, 416, 396, 470], radius=24, fill=(255, 255, 255), outline=accent, width=3)
        draw.text((256, 443), "BODY POSE CUE", font=fonts["label"], fill=accent, anchor="mm")
    elif category == "NUMBERS":
        draw.ellipse([76, 56, 436, 416], fill=(255, 255, 255), outline=accent, width=6)
        num_font = fonts["huge"] if len(extra) <= 2 else (fonts["big"] if len(extra) <= 4 else fonts["med"])
        draw.text((256, 206), extra, font=num_font, fill=accent, anchor="mm")
        draw.text((256, 344), emoji, font=fonts["emoji_small"], anchor="mm", embedded_color=True)
    else:
        # Standard crisp illustration card
        draw.ellipse([76, 66, 436, 426], fill=(255, 255, 255), outline=accent, width=6)
        # Subtle inner ring
        draw.ellipse([96, 86, 416, 406], outline=bottom, width=4)
        draw.text((256, 246), emoji, font=fonts["emoji_large"], anchor="mm", embedded_color=True)

    # Top-right subtle difficulty badge
    badge_colors = {"EASY": (22, 163, 74), "MEDIUM": (217, 119, 6), "HARD": (220, 38, 38)}
    b_col = badge_colors[difficulty]
    draw.rounded_rectangle([366, 30, 480, 68], radius=18, fill=b_col)
    draw.text((423, 49), difficulty, font=fonts["badge"], fill=(255, 255, 255), anchor="mm")

    out_path.parent.mkdir(parents=True, exist_ok=True)
    img.save(out_path, format="WEBP", quality=80, method=4)


def write_wav(path: Path, samples: List[float], sample_rate: int = 22050) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(path), "w") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(sample_rate)
        frames = bytearray()
        for s in samples:
            clamped = max(-1.0, min(1.0, s))
            frames.extend(struct.pack("<h", int(clamped * 32767)))
        wf.writeframes(bytes(frames))


def generate_sfx() -> None:
    sr = 22050

    def tone(freq: float, dur: float, amp: float = 0.5, fade: float = 0.02) -> List[float]:
        n = int(sr * dur)
        out = []
        for i in range(n):
            t = i / sr
            env = 1.0
            if t < fade:
                env = t / fade
            elif dur - t < fade:
                env = max(0.0, (dur - t) / fade)
            out.append(amp * env * math.sin(2 * math.pi * freq * t))
        return out

    # Short tick (last 5 seconds)
    write_wav(RAW_DIR / "sfx_tick.wav", tone(880.0, 0.08, 0.45, 0.01))
    # Cheerful two-note chime (Correct)
    write_wav(RAW_DIR / "sfx_correct.wav", tone(523.25, 0.11, 0.5) + tone(783.99, 0.22, 0.55))
    # Low double buzz (Time Up)
    write_wav(RAW_DIR / "sfx_timeup.wav", tone(220.0, 0.18, 0.55) + [0.0] * int(sr * 0.05) + tone(185.0, 0.28, 0.55))
    # Soft swoosh/pop (Skip)
    n_skip = int(sr * 0.12)
    skip_samples = [
        0.4 * (1.0 - i / n_skip) * math.sin(2 * math.pi * (420 + 380 * (i / n_skip)) * (i / sr))
        for i in range(n_skip)
    ]
    write_wav(RAW_DIR / "sfx_skip.wav", skip_samples)


def main() -> None:
    fonts = {
        "emoji_large": ImageFont.truetype(FONT_EMOJI_PATH, 160),
        "emoji_med": ImageFont.truetype(FONT_EMOJI_PATH, 78),
        "emoji_small": ImageFont.truetype(FONT_EMOJI_PATH, 64),
        "huge": ImageFont.truetype(FONT_BOLD_PATH, 160),
        "big": ImageFont.truetype(FONT_BOLD_PATH, 108),
        "med": ImageFont.truetype(FONT_BOLD_PATH, 68),
        "label": ImageFont.truetype(FONT_BOLD_PATH, 24),
        "badge": ImageFont.truetype(FONT_BOLD_PATH, 18),
    }

    cards_json = []
    total_count = 0

    for category, tiers in CATALOG_DATA.items():
        slug = CATEGORY_SLUGS[category]
        for difficulty, entries in tiers.items():
            for idx, (word, emoji, extra) in enumerate(entries, start=1):
                card_id = f"{slug}_{difficulty.lower()}_{idx:02d}"
                rel_asset = f"cards/{slug}/{card_id}.webp"
                out_path = ASSETS_DIR / rel_asset

                render_card_image(
                    category=category,
                    difficulty=difficulty,
                    word=word,
                    emoji=emoji,
                    extra=extra,
                    out_path=out_path,
                    fonts=fonts,
                )

                cards_json.append(
                    {
                        "id": card_id,
                        "word": word,
                        "category": category,
                        "difficulty": difficulty,
                        "assetPath": rel_asset,
                        "assetType": "ILLUSTRATION",
                        "license": "CC0-1.0",
                        "attribution": "Tebak Gaya Offline Illustrated Card Set (Generated Vector & Pictogram Assets)",
                    }
                )
                total_count += 1

    ASSETS_DIR.mkdir(parents=True, exist_ok=True)
    catalog_path = ASSETS_DIR / "catalog.json"
    with catalog_path.open("w", encoding="utf-8") as f:
        json.dump({"schemaVersion": 1, "cards": cards_json}, f, indent=2, ensure_ascii=False)

    generate_sfx()

    total_bytes = sum(p.stat().st_size for p in CARDS_DIR.rglob("*.webp"))
    print(f"Generated {total_count} cards + WebP assets ({total_bytes / (1024 * 1024):.2f} MB) and 4 SFX clips.")


if __name__ == "__main__":
    main()
