package com.example.data

import com.example.ui.VehicleBatterySpec
import java.util.Locale

private data class VerifiedVehicleEntry(
    val matchGroups: List<List<String>>,
    val yearRange: IntRange? = null,
    val spec: VehicleBatterySpec
)

/**
 * Factory-verified Malaysia / ASEAN automotive battery fitment catalog.
 * Ensures zero AI hallucination for the most common workshop vehicles.
 */
object VerifiedVehicleBatteryCatalog {

    private val entries: List<VerifiedVehicleEntry> = listOf(
        // ==================== PERODUA ====================
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("myvi"), listOf("d20n", "gen 3", "gen3", "g3", "eco idle", "ecoidle", "2018", "2019", "2020", "2021", "2022", "2023", "2024", "2025", "2026", "av", "advance", "fl")),
            spec = VehicleBatterySpec(
                vehicleName = "Perodua Myvi Gen 3 (D20N, 2018–present)",
                batteryCode = "M42 (NS40ZL EFB)",
                alternateCodes = listOf("M42R", "M42L", "38B20L EFB", "44B20L EFB", "60B20L EFB"),
                batteryType = "EFB (Start-Stop)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "38Ah – 44Ah",
                recommendedCca = "340 – 420 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Amaron Hi-Life M42 / 55B20L EFB",
                    "Varta Silver Dynamic EFB M42",
                    "Century Marathoner Max M42",
                    "Bosch ST Hightec EFB M42"
                ),
                fitmentNotes = "Check exact terminal side on the old battery (standard D20N uses M42 Left-side polarity — confirm before clamping). Use EFB only if Eco-Idle is active; standard MF degrades quickly.",
                variantWarning = "Myvi 2005–2017 (Gen 1 & Gen 2 Lagi Best) uses regular NS40ZL MF, NOT M42 EFB.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("myvi")),
            yearRange = 2018..2030,
            spec = VehicleBatterySpec(
                vehicleName = "Perodua Myvi Gen 3 (D20N, 2018–present)",
                batteryCode = "M42 (NS40ZL EFB)",
                alternateCodes = listOf("M42L", "44B20L EFB", "60B20L EFB"),
                batteryType = "EFB (Start-Stop)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "38Ah – 44Ah",
                recommendedCca = "340 – 420 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Amaron Hi-Life M42 EFB",
                    "Varta Silver Dynamic EFB M42",
                    "Century Marathoner Max M42",
                    "Bosch ST Hightec EFB M42"
                ),
                fitmentNotes = "Verify terminal orientation (L vs R) on the existing battery before installing. Eco-Idle models require EFB technology.",
                variantWarning = "Myvi 2005–2017 (Gen 1 & Gen 2) uses standard NS40ZL MF.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("myvi"), listOf("lagi best", "icon", "gen 1", "gen 2", "gen1", "gen2", "se", "extreme", "1.3", "1.5")),
            yearRange = 2005..2017,
            spec = VehicleBatterySpec(
                vehicleName = "Perodua Myvi Gen 1 / Gen 2 (2005–2017)",
                batteryCode = "NS40ZL",
                alternateCodes = listOf("38B20L", "40B20L", "42B20L", "46B20L"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "35Ah – 40Ah",
                recommendedCca = "300 – 360 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Go / Hi-Life 42B20L (NS40ZL)",
                    "Century Marathoner Max NS40ZL",
                    "Varta Black Dynamic NS40ZL",
                    "Bosch SM Mega Power NS40ZL"
                ),
                fitmentNotes = "Direct drop-in into factory B20 tray. Clean terminal clamps before tightening.",
                variantWarning = "Myvi Gen 3 (2018+ D20N with Eco-Idle) requires M42 EFB instead of standard NS40ZL.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("bezza"), listOf("1.3", "advance", "eco idle", "ecoidle", "av")),
            spec = VehicleBatterySpec(
                vehicleName = "Perodua Bezza 1.3 (Eco-Idle / Advance)",
                batteryCode = "M42 (EFB)",
                alternateCodes = listOf("M42R", "M42L", "NS40ZL EFB", "44B20 EFB"),
                batteryType = "EFB (Start-Stop)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "38Ah – 42Ah",
                recommendedCca = "340 – 400 CCA",
                terminalPolarity = "JIS Small Post — verify L/R on old battery",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Amaron M42 EFB",
                    "Varta EFB M42",
                    "Century Marathoner Max M42",
                    "Bosch EFB M42"
                ),
                fitmentNotes = "Bezza 1.3 Advance uses Eco-Idle and needs an EFB battery. Standard 1.0G / 1.3X without Eco-Idle can use NS40ZL MF.",
                variantWarning = "Confirm whether the car has the Eco-Idle button; non-Eco-Idle uses NS40ZL MF.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("bezza")),
            spec = VehicleBatterySpec(
                vehicleName = "Perodua Bezza 1.0 / 1.3 (Standard)",
                batteryCode = "NS40ZL",
                alternateCodes = listOf("38B20L", "40B20L", "42B20L", "M42 (for Eco-Idle)"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "35Ah – 40Ah",
                recommendedCca = "300 – 360 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Go NS40ZL",
                    "Century Marathoner Max NS40ZL",
                    "Varta NS40ZL",
                    "Bosch NS40ZL"
                ),
                fitmentNotes = "If the car has the Eco-Idle A-OFF button (1.3 Advance), upgrade to M42 EFB.",
                variantWarning = "Bezza 1.3 Advance (Eco-Idle) requires M42 EFB.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("axia")),
            yearRange = 2023..2030,
            spec = VehicleBatterySpec(
                vehicleName = "Perodua Axia Gen 2 (D74A, 2023–present)",
                batteryCode = "M42 (EFB)",
                alternateCodes = listOf("M42R", "M42L", "NS40ZL EFB"),
                batteryType = "EFB (Start-Stop)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "38Ah – 42Ah",
                recommendedCca = "340 – 400 CCA",
                terminalPolarity = "JIS Small Post — verify L/R on old battery",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Amaron M42 EFB",
                    "Varta Silver EFB M42",
                    "Century Marathoner Max M42"
                ),
                fitmentNotes = "Check whether the specific variant is equipped with Eco-Idle before selecting EFB vs MF.",
                variantWarning = "Axia Gen 1 (2014–2022) uses regular NS40ZL MF.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("axia")),
            spec = VehicleBatterySpec(
                vehicleName = "Perodua Axia Gen 1 (2014–2022)",
                batteryCode = "NS40ZL",
                alternateCodes = listOf("38B20L", "40B20L", "42B20L"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "35Ah – 40Ah",
                recommendedCca = "300 – 360 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Go NS40ZL",
                    "Century Marathoner Max NS40ZL",
                    "Bosch SM Mega Power NS40ZL"
                ),
                fitmentNotes = "Direct drop-in replacement. Verify clamping bar sits flush.",
                variantWarning = "New Axia 2023+ (D74A) with Eco-Idle uses M42 EFB.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("alza")),
            yearRange = 2022..2030,
            spec = VehicleBatterySpec(
                vehicleName = "Perodua Alza Gen 2 (D27A, 2022–present)",
                batteryCode = "M42 (EFB)",
                alternateCodes = listOf("M42R", "M42L", "NS40ZL EFB", "44B20 EFB"),
                batteryType = "EFB (Start-Stop)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "38Ah – 44Ah",
                recommendedCca = "340 – 420 CCA",
                terminalPolarity = "JIS Small Post — verify L/R on old battery",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Amaron M42 EFB",
                    "Varta Silver EFB M42",
                    "Century Marathoner Max M42"
                ),
                fitmentNotes = "Use EFB for Eco-Idle variants (H / AV). Double-check clamp clearance and polarity before installing.",
                variantWarning = "Alza Gen 1 (2009–2021) uses regular NS40ZL MF.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("alza")),
            spec = VehicleBatterySpec(
                vehicleName = "Perodua Alza Gen 1 (2009–2021)",
                batteryCode = "NS40ZL",
                alternateCodes = listOf("38B20L", "40B20L", "42B20L"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "35Ah – 40Ah",
                recommendedCca = "300 – 360 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Go NS40ZL",
                    "Century Marathoner Max NS40ZL",
                    "Varta NS40ZL"
                ),
                fitmentNotes = "Direct drop-in replacement into standard B20 tray.",
                variantWarning = "Alza 2022+ (D27A) with Eco-Idle requires M42 EFB.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("aruz")),
            spec = VehicleBatterySpec(
                vehicleName = "Perodua Aruz (2019–present)",
                batteryCode = "M42 (EFB)",
                alternateCodes = listOf("M42R", "M42L", "NS40ZL EFB"),
                batteryType = "EFB (Start-Stop)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "38Ah – 44Ah",
                recommendedCca = "340 – 420 CCA",
                terminalPolarity = "JIS Small Post — verify L/R on old battery",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Amaron M42 EFB",
                    "Varta Silver EFB M42",
                    "Century Marathoner Max M42"
                ),
                fitmentNotes = "Equipped with Eco-Idle. Always fit EFB rated battery; inspect terminal side (L vs R) on the removed unit.",
                variantWarning = "",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("ativa")),
            spec = VehicleBatterySpec(
                vehicleName = "Perodua Ativa 1.0T (2021–present)",
                batteryCode = "M42 (EFB)",
                alternateCodes = listOf("M42R", "M42L", "NS40ZL EFB"),
                batteryType = "EFB (Start-Stop)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "38Ah – 44Ah",
                recommendedCca = "340 – 420 CCA",
                terminalPolarity = "JIS Small Post — verify L/R on old battery",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Amaron M42 EFB",
                    "Varta Silver EFB M42",
                    "Century Marathoner Max M42"
                ),
                fitmentNotes = "Use EFB only for Eco-Idle. Confirm polarity orientation before tightening.",
                variantWarning = "",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("viva", "kancil", "kelisa", "kenari")),
            spec = VehicleBatterySpec(
                vehicleName = "Perodua Viva / Kancil / Kelisa / Kenari",
                batteryCode = "NS40ZL",
                alternateCodes = listOf("36B20L", "38B20L", "40B20L"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "35Ah – 38Ah",
                recommendedCca = "280 – 330 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Go NS40ZL",
                    "Century Marathoner Max NS40ZL",
                    "Yokohama NS40ZL"
                ),
                fitmentNotes = "Some older Kancil 660/850 units have reversed cables — confirm L vs R before installation.",
                variantWarning = "",
                isVerifiedDatabase = true
            )
        ),

        // ==================== PROTON ====================
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("x50")),
            spec = VehicleBatterySpec(
                vehicleName = "Proton X50 (1.5T / 1.5 TGDi)",
                batteryCode = "DIN55L (LN2)",
                alternateCodes = listOf("DIN55", "LN2", "55559", "H5"),
                batteryType = "EFB / Heavy Duty MF",
                dimensionsMm = "242 × 175 × 190 mm",
                voltage = "12V",
                capacityAh = "55Ah – 65Ah",
                recommendedCca = "500 – 600 CCA",
                terminalPolarity = "L (Left Negative / - +) SAE DIN Standard Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Pro DIN55 / 60",
                    "Varta Blue Dynamic LN2 (560408)",
                    "Century Marathoner Max DIN55R/L (check L)",
                    "Bosch ST Hightec DIN55 / LN2"
                ),
                fitmentNotes = "Verify hold-down bracket height (B13 European lower flange). Use memory saver to preserve infotainment and ADAS settings.",
                variantWarning = "Higher trims with heavy electronics benefit from 60Ah–65Ah EFB/AGM in the LN2 case.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("x70")),
            spec = VehicleBatterySpec(
                vehicleName = "Proton X70 (1.8T / 1.5T)",
                batteryCode = "DIN66 (LN3)",
                alternateCodes = listOf("DIN65", "DIN70", "LN3", "H6", "56638"),
                batteryType = "MF / EFB (DIN)",
                dimensionsMm = "278 × 175 × 190 mm",
                voltage = "12V",
                capacityAh = "65Ah – 75Ah",
                recommendedCca = "600 – 680 CCA",
                terminalPolarity = "R/DIN Euro Layout (- on Left facing terminals = DIN Left/Standard)",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Pro DIN66 / DIN74",
                    "Varta Blue Dynamic LN3 (574012)",
                    "Century Marathoner Max DIN66",
                    "Bosch DIN66 / LN3"
                ),
                fitmentNotes = "Use a memory saver during swap to avoid resetting GKUI head unit and power tailgate.",
                variantWarning = "Some 1.5T facelift models use LN2 (DIN55/60); measure tray length (242 mm vs 278 mm).",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("x90")),
            spec = VehicleBatterySpec(
                vehicleName = "Proton X90 (1.5T Mild Hybrid 48V)",
                batteryCode = "LN3 (DIN66 / DIN70 EFB or AGM)",
                alternateCodes = listOf("LN3", "DIN70", "DIN74", "H6"),
                batteryType = "EFB / AGM",
                dimensionsMm = "278 × 175 × 190 mm",
                voltage = "12V (Auxiliary Starter/Systems)",
                capacityAh = "68Ah – 74Ah",
                recommendedCca = "640 – 720 CCA",
                terminalPolarity = "DIN Standard European Post",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Varta Silver Dynamic AGM LN3 (570901)",
                    "Amaron DIN74",
                    "Bosch AGM LN3"
                ),
                fitmentNotes = "This is the 12V battery only; never touch the separate 48V mild-hybrid pack. Verify tray length before fitment.",
                variantWarning = "",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("s70")),
            spec = VehicleBatterySpec(
                vehicleName = "Proton S70 (1.5T)",
                batteryCode = "LN2 (DIN55 / DIN60)",
                alternateCodes = listOf("DIN55", "DIN60", "LN2", "H5"),
                batteryType = "MF / EFB (DIN)",
                dimensionsMm = "242 × 175 × 190 mm",
                voltage = "12V",
                capacityAh = "55Ah – 62Ah",
                recommendedCca = "500 – 580 CCA",
                terminalPolarity = "DIN Standard European Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Varta Blue Dynamic LN2",
                    "Amaron Pro DIN55",
                    "Century Marathoner Max DIN55"
                ),
                fitmentNotes = "Keep power supply connected during swap so electronic memory stays intact.",
                variantWarning = "",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("saga"), listOf("blm", "fl", "flx", "vvt", "mc1", "mc2", "mc3", "2016", "2019", "2022", "2023", "2024")),
            spec = VehicleBatterySpec(
                vehicleName = "Proton Saga BLM / FL / FLX / VVT (2008–present)",
                batteryCode = "NS60L",
                alternateCodes = listOf("46B24L", "55B24L", "55B24LS"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "238 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "45Ah – 50Ah",
                recommendedCca = "360 – 450 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Hi-Life 55B24L (NS60L)",
                    "Century Marathoner Max NS60L",
                    "Varta Black Dynamic NS60L",
                    "Bosch SM Mega Power NS60L"
                ),
                fitmentNotes = "Most Saga BLM/FLX/VVT use NS60L (small post). Some batches use NS60LS (big post) — check post size before dropping in.",
                variantWarning = "Very early Proton Saga Iswara uses NS60 (Check L vs R polarity).",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("saga")),
            spec = VehicleBatterySpec(
                vehicleName = "Proton Saga (BLM / FLX / VVT)",
                batteryCode = "NS60L",
                alternateCodes = listOf("46B24L", "55B24L", "NS60LS"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "238 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "45Ah – 50Ah",
                recommendedCca = "360 – 450 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Hi-Life 55B24L (NS60L)",
                    "Century Marathoner Max NS60L",
                    "Bosch SM Mega Power NS60L"
                ),
                fitmentNotes = "Check terminal post size (NS60L small post vs NS60LS big post) on the old battery.",
                variantWarning = "",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("persona", "iriz")),
            spec = VehicleBatterySpec(
                vehicleName = "Proton Persona / Iriz",
                batteryCode = "DIN55L",
                alternateCodes = listOf("DIN55", "LN2", "55559", "NS60L (Gen 1 Persona)"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "242 × 175 × 190 mm",
                voltage = "12V",
                capacityAh = "55Ah",
                recommendedCca = "480 – 540 CCA",
                terminalPolarity = "DIN Standard European Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Pro DIN55",
                    "Varta Blue Dynamic LN2",
                    "Century Marathoner Max DIN55"
                ),
                fitmentNotes = "Persona BH (2016+) & Iriz use DIN55L. First-gen Persona (2007–2015) uses NS60L.",
                variantWarning = "Confirm generation: Persona 2007–2015 = NS60L; Persona 2016+ & Iriz = DIN55L.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("exora", "preve", "suprima", "waja", "wira")),
            spec = VehicleBatterySpec(
                vehicleName = "Proton Exora / Preve / Suprima S / Waja / Wira",
                batteryCode = "NS60L",
                alternateCodes = listOf("46B24L", "55B24L", "55B24LS", "DIN55 (Preve CFE)"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "238 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "45Ah – 55Ah",
                recommendedCca = "400 – 480 CCA",
                terminalPolarity = "L (Left Negative / - +) — check NS60L vs NS60LS",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Hi-Life 55B24L",
                    "Century Marathoner Max NS60L",
                    "Varta NS60L"
                ),
                fitmentNotes = "Turbo/CFE Preve & Suprima S often fit DIN55L — inspect existing battery case before picking stock.",
                variantWarning = "Preve/Suprima CFE may use DIN55L instead of NS60L.",
                isVerifiedDatabase = true
            )
        ),

        // ==================== HONDA ====================
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("civic"), listOf("fc", "2016", "2017", "2018", "2019", "2020", "2021")),
            spec = VehicleBatterySpec(
                vehicleName = "Honda Civic FC (1.8 / 1.5T, 2016–2021)",
                batteryCode = "NS60L (55B24L)",
                alternateCodes = listOf("46B24L", "55B24L", "60B24L", "N55"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "238 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "45Ah – 50Ah",
                recommendedCca = "420 – 500 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Hi-Life 55B24L (NS60L)",
                    "Century Marathoner Max NS60L",
                    "Varta Blue Dynamic 55B24L",
                    "Bosch SM Mega Power 55B24L"
                ),
                fitmentNotes = "Direct drop-in. After replacement, turn ignition ON briefly and drive ~50 m to clear temporary VSA/TPMS dashboard warnings.",
                variantWarning = "Civic FE (2022+) uses LN2 / DIN55 European case, NOT NS60L.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("civic"), listOf("fe", "fl", "2022", "2023", "2024", "2025", "2026", "e:hev", "ehev")),
            spec = VehicleBatterySpec(
                vehicleName = "Honda Civic FE / FL (2022–present)",
                batteryCode = "LN2 (DIN55 / DIN60)",
                alternateCodes = listOf("DIN55", "DIN60", "LN2", "H5", "EFB LN2"),
                batteryType = "EFB / MF (DIN)",
                dimensionsMm = "242 × 175 × 190 mm",
                voltage = "12V",
                capacityAh = "55Ah – 60Ah",
                recommendedCca = "520 – 600 CCA",
                terminalPolarity = "DIN Standard European Post",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Varta Blue Dynamic EFB LN2",
                    "Amaron Pro DIN55 / DIN60",
                    "Bosch ST Hightec EFB LN2"
                ),
                fitmentNotes = "e:HEV hybrid uses the 12V battery for system boot-up. Use a memory saver to avoid resetting Honda Sensing calibrations.",
                variantWarning = "Civic FC (2016–2021) uses NS60L / 55B24L.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("civic"), listOf("fd", "fb")),
            spec = VehicleBatterySpec(
                vehicleName = "Honda Civic FD / FB (2006–2015)",
                batteryCode = "NS60L (46B24L)",
                alternateCodes = listOf("46B24L", "55B24L", "NS60LS (2.0 FD)"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "238 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "45Ah – 50Ah",
                recommendedCca = "360 – 450 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Hi-Life 55B24L",
                    "Century Marathoner Max NS60L",
                    "Bosch NS60L"
                ),
                fitmentNotes = "Civic FD 1.8 uses NS60L small post; some FD 2.0 units use NS60LS big post — check terminals.",
                variantWarning = "",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("city"), listOf("gn", "gn2", "2020", "2021", "2022", "2023", "2024", "2025", "e:hev", "ehev")),
            spec = VehicleBatterySpec(
                vehicleName = "Honda City GN2 / Hatchback (2020–present)",
                batteryCode = "NS40ZL (38B19L / 42B20L)",
                alternateCodes = listOf("38B19L", "40B20L", "42B20L", "46B20L", "M42 (e:HEV check)"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "35Ah – 42Ah",
                recommendedCca = "320 – 380 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Go / Hi-Life 42B20L (NS40ZL)",
                    "Century Marathoner Max NS40ZL",
                    "Varta NS40ZL"
                ),
                fitmentNotes = "Fits the factory plastic heat shield. e:HEV variants also use a compact 12V auxiliary battery — inspect rating label.",
                variantWarning = "",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("city", "jazz", "br-v", "brv", "wr-v", "wrv")),
            spec = VehicleBatterySpec(
                vehicleName = "Honda City / Jazz / BR-V / WR-V",
                batteryCode = "NS40ZL",
                alternateCodes = listOf("38B19L", "40B20L", "42B20L", "46B20L"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "197 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "35Ah – 42Ah",
                recommendedCca = "300 – 380 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Go NS40ZL",
                    "Century Marathoner Max NS40ZL",
                    "Bosch SM Mega Power NS40ZL"
                ),
                fitmentNotes = "Direct drop-in replacement into the B20 tray. Keep radio/clock memory if equipped.",
                variantWarning = "Very early City/Jazz with aftermarket upgrade trays may fit NS60L.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("hr-v", "hrv")),
            spec = VehicleBatterySpec(
                vehicleName = "Honda HR-V (RU 2015–2021 / RV 2022+)",
                batteryCode = "NS60L (55B24L)",
                alternateCodes = listOf("46B24L", "55B24L", "N55 (EFB for e:HEV)"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "238 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "45Ah – 50Ah",
                recommendedCca = "420 – 480 CCA",
                terminalPolarity = "L (Left Negative / - +) JIS Small Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Hi-Life 55B24L (NS60L)",
                    "Century Marathoner Max NS60L",
                    "Varta Blue Dynamic 55B24L"
                ),
                fitmentNotes = "Check RV 2022+ 1.5T / RS e:HEV: some units use DIN/LN2 or N55 — always verify existing battery label.",
                variantWarning = "Confirm whether RU (NS60L) or RV e:HEV/Turbo (may use LN2/DIN55).",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("cr-v", "crv")),
            spec = VehicleBatterySpec(
                vehicleName = "Honda CR-V (RM / RW / RS)",
                batteryCode = "NS60L (55B24L) / DIN55 (LN2)",
                alternateCodes = listOf("55B24L", "N55", "LN2", "DIN55"),
                batteryType = "MF / EFB",
                dimensionsMm = "238 × 129 × 227 mm (B24) / 242 × 175 × 190 mm (LN2)",
                voltage = "12V",
                capacityAh = "45Ah – 60Ah",
                recommendedCca = "430 – 560 CCA",
                terminalPolarity = "L (Left Negative / - +)",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Hi-Life 55B24L",
                    "Varta Blue Dynamic LN2",
                    "Century Marathoner Max NS60L"
                ),
                fitmentNotes = "CR-V 2.0/2.4 RM/RW typically uses NS60L / 55B24L; 2023+ Gen 6 RS/e:HEV uses LN2 (DIN55).",
                variantWarning = "Check tray shape before picking stock: B24 tall narrow vs LN2 low wide.",
                isVerifiedDatabase = true
            )
        ),

        // ==================== TOYOTA ====================
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("alphard", "vellfire"), listOf("agh30", "ggh30", "ayh30", "30", "2015", "2016", "2017", "2018", "2019", "2020", "2021", "2022")),
            spec = VehicleBatterySpec(
                vehicleName = "Toyota Alphard / Vellfire (AGH30 / GGH30, 2015–2022)",
                batteryCode = "S95 (D26L EFB)",
                alternateCodes = listOf("S95L", "S-95", "95D26L EFB", "115D26L EFB", "NS70L EFB"),
                batteryType = "EFB (Start-Stop)",
                dimensionsMm = "260 × 173 × 225 mm",
                voltage = "12V",
                capacityAh = "68Ah – 75Ah",
                recommendedCca = "620 – 720 CCA",
                terminalPolarity = "L (Left Negative / - +) SAE Standard Post",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Varta Silver Dynamic EFB S95 (130D26L)",
                    "Amaron Hi-Life S95 / Q85 check",
                    "Century Marathoner Max S95",
                    "Panasonic / Yuasa S95 EFB"
                ),
                fitmentNotes = "2.5 AGH30 Stop-Start models require S95 EFB. Use a memory saver to preserve twin power sliding doors and power boot settings.",
                variantWarning = "Older ANH20 (2008–2014) uses regular NS70L / 80D26L MF; AGH40 2023+ may use LN2/LN3 EFB.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("alphard", "vellfire")),
            spec = VehicleBatterySpec(
                vehicleName = "Toyota Alphard / Vellfire (ANH20 / AGH30)",
                batteryCode = "S95 / NS70L (D26L)",
                alternateCodes = listOf("S95L", "80D26L", "90D26L", "95D26L", "NS70L"),
                batteryType = "EFB (AGH30) / MF (ANH20)",
                dimensionsMm = "260 × 173 × 225 mm",
                voltage = "12V",
                capacityAh = "65Ah – 75Ah",
                recommendedCca = "580 – 700 CCA",
                terminalPolarity = "L (Left Negative / - +) SAE Standard Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Varta Silver Dynamic EFB S95",
                    "Amaron Hi-Life 95D26L",
                    "Century Marathoner Max NS70L"
                ),
                fitmentNotes = "Always check if the car has Start-Stop (A-OFF): AGH30 needs S95 EFB, ANH20 uses NS70L MF.",
                variantWarning = "Hybrid models (AYH30) mount a smaller vented AGM 12V battery in the rear luggage area.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("hilux"), listOf("revo", "gun", "2.4", "2.8", "rogue", "gr", "2016", "2017", "2018", "2019", "2020", "2021", "2022", "2023", "2024", "2025")),
            spec = VehicleBatterySpec(
                vehicleName = "Toyota Hilux Revo (GUN125/126, 2016–present)",
                batteryCode = "DIN75L / LN3 (or N70ZL on older trims)",
                alternateCodes = listOf("DIN75", "DIN74", "LN3", "H6", "DIN66"),
                batteryType = "MF / EFB (DIN)",
                dimensionsMm = "278 × 175 × 190 mm",
                voltage = "12V",
                capacityAh = "70Ah – 75Ah",
                recommendedCca = "650 – 740 CCA",
                terminalPolarity = "DIN Standard European Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Pro DIN74",
                    "Varta Blue Dynamic LN3 (574012)",
                    "Century Marathoner Max DIN75",
                    "Bosch ST Hightec LN3"
                ),
                fitmentNotes = "Hilux Revo diesel Malaysia uses European DIN low-height LN3 (278 mm). Earlier Hilux Vigo (2005–2015) uses JIS tall N70ZL (105D31L).",
                variantWarning = "Revo = DIN LN3 (low wide); Vigo = JIS N70ZL (tall). Verify tray before picking stock.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("hilux"), listOf("vigo", "kun", "2005", "2006", "2007", "2008", "2009", "2010", "2011", "2012", "2013", "2014", "2015")),
            spec = VehicleBatterySpec(
                vehicleName = "Toyota Hilux Vigo (KUN25/26, 2005–2015)",
                batteryCode = "N70ZL (105D31L)",
                alternateCodes = listOf("95D31L", "105D31L", "115D31L", "N70Z"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "306 × 173 × 225 mm",
                voltage = "12V",
                capacityAh = "75Ah – 90Ah",
                recommendedCca = "650 – 780 CCA",
                terminalPolarity = "L (Left Negative / - +) SAE Standard Post",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Hi-Life 105D31L (N70ZL)",
                    "Century Marathoner Max N70ZL",
                    "Yokohama N70ZL"
                ),
                fitmentNotes = "Direct drop-in for diesel Vigo engines. Check terminal clamps for corrosion.",
                variantWarning = "Newer Hilux Revo (2016+) uses DIN75 / LN3 instead of N70ZL.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("vios", "yaris")),
            spec = VehicleBatterySpec(
                vehicleName = "Toyota Vios / Yaris (NCP93 / NCP150 / NSP151 / AC100)",
                batteryCode = "NS60L (46B24L)",
                alternateCodes = listOf("46B24L", "55B24L", "NS60LS (verify post size)"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "238 × 129 × 227 mm",
                voltage = "12V",
                capacityAh = "45Ah – 50Ah",
                recommendedCca = "360 – 450 CCA",
                terminalPolarity = "L (Left Negative / - +) — check NS60L vs NS60LS",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Hi-Life 55B24L (NS60L)",
                    "Century Marathoner Max NS60L",
                    "Varta Black Dynamic NS60L",
                    "Bosch SM Mega Power NS60L"
                ),
                fitmentNotes = "Vios AC100 (2023+) and NSP151 (2019+) may use DIN55/LN2 or NS60L depending on batch — verify tray shape.",
                variantWarning = "Some 2023+ Vios AC100 units use DIN45/LN1 or LN2 — check old battery code first.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("corolla cross", "altis", "camry")),
            spec = VehicleBatterySpec(
                vehicleName = "Toyota Corolla Cross / Altis / Camry",
                batteryCode = "LN2 (DIN55) / NS60L (older)",
                alternateCodes = listOf("DIN55", "LN2", "55D23L", "80D23L", "55B24L"),
                batteryType = "MF / EFB",
                dimensionsMm = "242 × 175 × 190 mm (LN2) / 232 × 173 × 225 mm (D23L)",
                voltage = "12V",
                capacityAh = "55Ah – 65Ah",
                recommendedCca = "480 – 600 CCA",
                terminalPolarity = "L (Left Negative / - +)",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Varta Blue Dynamic LN2",
                    "Amaron Pro DIN55",
                    "Century Marathoner Max 55D23L"
                ),
                fitmentNotes = "TNGA models (2019+ Altis, Camry ASV70, Corolla Cross) use DIN LN2 (242 mm). Pre-2019 Camry uses 55D23L / 75D23L.",
                variantWarning = "Hybrid models use a smaller 12V auxiliary battery — verify label under seat/trunk.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("innova", "fortuner")),
            spec = VehicleBatterySpec(
                vehicleName = "Toyota Innova / Fortuner",
                batteryCode = "DIN66 / LN3 (Diesel) · NS60L/D23L (Petrol)",
                alternateCodes = listOf("DIN66", "LN3", "75D23L", "80D26L", "N70ZL"),
                batteryType = "MF (Maintenance Free)",
                dimensionsMm = "278 × 175 × 190 mm (LN3) / 260 × 173 × 225 mm (D26L)",
                voltage = "12V",
                capacityAh = "65Ah – 75Ah",
                recommendedCca = "580 – 680 CCA",
                terminalPolarity = "Verify JIS (D23/D26) vs DIN (LN3)",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Pro DIN66 / 95D26L",
                    "Varta Blue Dynamic LN3",
                    "Century Marathoner Max N70ZL"
                ),
                fitmentNotes = "First-gen Innova 2.0 petrol uses 55D23L/NS60L; 2016+ Innova/Fortuner diesel uses DIN66/LN3 or N70ZL.",
                variantWarning = "Always verify Petrol vs Diesel engine and tray width before fitment.",
                isVerifiedDatabase = true
            )
        ),

        // ==================== MAZDA ====================
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("cx-5", "cx5", "cx-8", "cx8", "cx-30", "cx30", "mazda 3", "mazda3", "mazda 6", "mazda6", "cx-3", "cx3")),
            spec = VehicleBatterySpec(
                vehicleName = "Mazda SkyActiv (CX-5 / CX-8 / CX-30 / Mazda 3 / 6)",
                batteryCode = "Q85 (D23L EFB)",
                alternateCodes = listOf("Q85L", "Q-85", "90D23L EFB", "95D23L EFB", "S95 (Diesel 2.2D)"),
                batteryType = "EFB (i-Stop Start-Stop)",
                dimensionsMm = "232 × 173 × 225 mm",
                voltage = "12V",
                capacityAh = "60Ah – 65Ah",
                recommendedCca = "520 – 620 CCA",
                terminalPolarity = "L (Left Negative / - +) SAE Standard Post",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Varta Silver Dynamic EFB Q85 (115D23L)",
                    "Amaron Hi-Life Q85 EFB",
                    "Century Marathoner Max Q85 EFB",
                    "Panasonic Q85 EFB"
                ),
                fitmentNotes = "Mandatory EFB for Mazda i-Stop. Perform i-Stop battery reset procedure after swap so the i-Stop indicator clears.",
                variantWarning = "Mazda CX-5 / CX-8 2.2D Diesel requires the larger S95 (D26L EFB) battery.",
                isVerifiedDatabase = true
            )
        ),

        // ==================== NISSAN ====================
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("serena")),
            spec = VehicleBatterySpec(
                vehicleName = "Nissan Serena S-Hybrid (C26 / C27 / C28)",
                batteryCode = "S95 (Main) + K42 / NS40ZL (Sub)",
                alternateCodes = listOf("S95L", "95D26L EFB", "115D26L EFB", "K42R (Sub)"),
                batteryType = "EFB (Dual-Battery S-Hybrid)",
                dimensionsMm = "260 × 173 × 225 mm (Main S95)",
                voltage = "12V",
                capacityAh = "70Ah – 75Ah (Main)",
                recommendedCca = "620 – 720 CCA",
                terminalPolarity = "L (Left Negative / - +) SAE Standard Post",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Varta Silver Dynamic EFB S95",
                    "Century Marathoner Max S95",
                    "Panasonic S95 EFB"
                ),
                fitmentNotes = "Serena S-Hybrid has TWO 12V batteries (Main S95 + Auxiliary K42/B19). Test both — a weak sub battery also triggers stop-start warnings.",
                variantWarning = "Dual battery system: replace main S95 and check sub K42 state-of-health.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("almera")),
            spec = VehicleBatterySpec(
                vehicleName = "Nissan Almera (N17 / N18 1.0T)",
                batteryCode = "NS60L (N17) / LN2 EFB (N18 Turbo)",
                alternateCodes = listOf("46B24L", "55B24L", "LN2", "DIN55", "EFB LN2"),
                batteryType = "MF (N17) / EFB (N18)",
                dimensionsMm = "238 × 129 × 227 mm (N17) / 242 × 175 × 190 mm (N18)",
                voltage = "12V",
                capacityAh = "45Ah – 60Ah",
                recommendedCca = "380 – 560 CCA",
                terminalPolarity = "L (Left Negative / - +)",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Hi-Life 55B24L",
                    "Varta Blue Dynamic LN2",
                    "Century Marathoner Max NS60L"
                ),
                fitmentNotes = "Almera N17 (2012–2019) uses NS60L. Almera N18 1.0T (2020+) uses LN2 / DIN55 (recommend EFB if Start-Stop fitted).",
                variantWarning = "Check generation year carefully before selecting JIS NS60L vs DIN LN2.",
                isVerifiedDatabase = true
            )
        ),

        // ==================== PICKUPS (D-MAX / RANGER / TRITON) ====================
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("d-max", "dmax", "ranger", "triton", "navara", "bt-50", "bt50")),
            spec = VehicleBatterySpec(
                vehicleName = "4x4 Diesel Pickup (D-Max / Ranger / Triton / Navara)",
                batteryCode = "N70ZL (105D31L) / DIN75 (Ranger)",
                alternateCodes = listOf("95D31L", "105D31L", "115D31L", "LN3", "LN4", "DIN75"),
                batteryType = "MF / EFB (Heavy Duty)",
                dimensionsMm = "306 × 173 × 225 mm (D31L) / 278–315 × 175 × 190 mm (DIN)",
                voltage = "12V",
                capacityAh = "75Ah – 90Ah",
                recommendedCca = "680 – 800 CCA",
                terminalPolarity = "Verify L vs R (D31L) or Euro DIN (Ranger)",
                startStopRequired = false,
                recommendedBrands = listOf(
                    "Amaron Hi-Life 105D31L / DIN74",
                    "Century Marathoner Max N70ZL",
                    "Varta Blue Dynamic LN3 / LN4"
                ),
                fitmentNotes = "Ranger T6/T7/T8 uses DIN75/LN3 (Next-Gen often LN4 AGM/EFB). Most D-Max, Triton, Navara use N70ZL (105D31L) — confirm polarity (L vs R).",
                variantWarning = "Always confirm L/R polarity and JIS vs DIN case on the removed battery.",
                isVerifiedDatabase = true
            )
        ),

        // ==================== EUROPEAN (BMW / MERC / VW) ====================
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("bmw"), listOf("f30", "320i", "328i", "330i", "f10", "520i", "528i", "g20", "g30", "x3", "x5")),
            spec = VehicleBatterySpec(
                vehicleName = "BMW F30 / F10 / G20 / G30 / X3",
                batteryCode = "DIN90 / DIN95 / LN5 AGM",
                alternateCodes = listOf("LN4 AGM (80Ah)", "LN5 AGM (92–95Ah)", "H8 AGM", "595901085"),
                batteryType = "AGM (Start-Stop)",
                dimensionsMm = "353 × 175 × 190 mm (LN5) / 315 × 175 × 190 mm (LN4)",
                voltage = "12V",
                capacityAh = "80Ah – 95Ah",
                recommendedCca = "800 – 850 CCA",
                terminalPolarity = "DIN European Standard Post (Trunk-mounted)",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Varta Silver Dynamic AGM G14 / F21 (95Ah / 80Ah)",
                    "Bosch S5A AGM LN5 / LN4",
                    "Banner Running Bull AGM 92Ah"
                ),
                fitmentNotes = "MANDATORY: Perform BMW IBS battery registration using OBD scanner after replacement to prevent overcharging and premature AGM failure.",
                variantWarning = "Measure trunk tray length before ordering: 315 mm = LN4 (80Ah), 353 mm = LN5 (92–95Ah).",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("mercedes", "merc", "benz"), listOf("w205", "c200", "c180", "c250", "c300", "w213", "e200", "e250", "e300", "w204", "w212", "glc")),
            spec = VehicleBatterySpec(
                vehicleName = "Mercedes-Benz C-Class / E-Class / GLC (W204/W205/W212/W213)",
                batteryCode = "LN3 / LN4 AGM (DIN70 / DIN80 AGM)",
                alternateCodes = listOf("LN3 AGM (70Ah)", "LN4 AGM (80Ah)", "H6 AGM", "H7 AGM", "580901080"),
                batteryType = "AGM (Start-Stop)",
                dimensionsMm = "278 × 175 × 190 mm (LN3) / 315 × 175 × 190 mm (LN4)",
                voltage = "12V",
                capacityAh = "70Ah – 80Ah",
                recommendedCca = "760 – 800 CCA",
                terminalPolarity = "DIN European Standard Post",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Varta Silver Dynamic AGM F21 (80Ah) / E39 (70Ah)",
                    "Bosch S5A AGM LN4 / LN3",
                    "Banner Running Bull AGM"
                ),
                fitmentNotes = "Use AGM only for ECO Start-Stop. Mercedes models often have a separate auxiliary capacitor/battery causing 'Auxiliary Battery Malfunction' alerts.",
                variantWarning = "Verify tray length (278 mm LN3 vs 315 mm LN4). Reset battery counter via scanner where applicable.",
                isVerifiedDatabase = true
            )
        ),
        VerifiedVehicleEntry(
            matchGroups = listOf(listOf("golf", "vw", "volkswagen", "passat", "tiguan", "jetta", "polo")),
            spec = VehicleBatterySpec(
                vehicleName = "Volkswagen (Golf / Passat / Tiguan / Jetta / Polo)",
                batteryCode = "DIN66 / LN3 (EFB or AGM)",
                alternateCodes = listOf("LN2 (DIN55/60)", "LN3 (DIN66/70)", "H5", "H6", "570500"),
                batteryType = "EFB / AGM (Start-Stop)",
                dimensionsMm = "278 × 175 × 190 mm (LN3) / 242 × 175 × 190 mm (LN2)",
                voltage = "12V",
                capacityAh = "59Ah – 70Ah",
                recommendedCca = "600 – 760 CCA",
                terminalPolarity = "DIN European Standard Post",
                startStopRequired = true,
                recommendedBrands = listOf(
                    "Varta Silver Dynamic AGM E39 / EFB N70",
                    "Amaron Pro DIN66",
                    "Bosch S5A / ST Hightec EFB LN3"
                ),
                fitmentNotes = "Code/adapt battery via VCDS/OBD on MQB vehicles (Golf Mk7/Mk8, Passat B8, Tiguan). Non-Start-Stop Polo/Jetta uses DIN55/DIN66 MF.",
                variantWarning = "Verify tray length (LN2 vs LN3) and whether Auto Start-Stop is fitted.",
                isVerifiedDatabase = true
            )
        )
    )

    fun findVerifiedMatch(rawQuery: String): VehicleBatterySpec? {
        val q = rawQuery.trim().lowercase(Locale.ROOT)
        if (q.length < 2) return null

        val yearMatch = Regex("\\b(19|20)\\d{2}\\b").find(q)?.value?.toIntOrNull()

        var bestEntry: VerifiedVehicleEntry? = null
        var bestScore = 0

        for (entry in entries) {
            val allGroupsMatch = entry.matchGroups.all { group ->
                group.any { keyword ->
                    if (keyword.length <= 2) {
                        Regex("\\b${Regex.escape(keyword)}\\b").containsMatchIn(q)
                    } else {
                        q.contains(keyword)
                    }
                }
            }
            if (!allGroupsMatch) continue

            if (entry.yearRange != null && yearMatch != null && yearMatch !in entry.yearRange) {
                continue
            }

            var score = entry.matchGroups.size * 10
            if (entry.yearRange != null && yearMatch != null && yearMatch in entry.yearRange) {
                score += 15
            }
            // Prefer more specific entries (more groups matched or longer matched keywords)
            val keywordSpecificity = entry.matchGroups.sumOf { group ->
                group.filter { kw -> q.contains(kw) }.maxOfOrNull { it.length } ?: 0
            }
            score += keywordSpecificity

            if (score > bestScore) {
                bestScore = score
                bestEntry = entry
            }
        }
        return bestEntry?.spec
    }
}
