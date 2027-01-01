package com.spyderrex.collider.sim

import java.util.Locale
import kotlin.math.*

object Fmt {
    fun n(x: Double, d: Int = 0) = String.format(Locale.US, "%,.${d}f", x)
    /** Big counts in plain words. */
    fun big(x: Double): String { val a = abs(x); return when { a < 1e4 -> n(x); a < 1e6 -> n((x / 1000).roundToLong() * 1000.0); a < 1e9 -> "${g(x / 1e6)} million"; a < 1e12 -> "${g(x / 1e9)} billion"; a < 1e15 -> "${g(x / 1e12)} trillion"; else -> "${g(x / 1e15)} quadrillion" } }
    fun g(x: Double): String { val a = abs(x); return if (a >= 100) n(x) else if (a >= 10) n(x, 1).removeSuffix(".0") else n(x, 2).trimEnd('0').trimEnd('.') }
    fun energy(gev: Double) = if (gev >= 1000) "${n(gev / 1000, 2).trimEnd('0').trimEnd('.')} TeV" else if (gev >= 1) "${g(gev)} GeV" else "${g(gev * 1000)} MeV"
    fun small(m: Double): String = when { m >= 1 -> "${g(m)} m"; m >= 1e-3 -> "${g(m * 1000)} mm"; m >= 1e-6 -> "${g(m * 1e6)} microns"; else -> "${g(m * 1e9)} nanometers" }
    fun wait(s: Double): String = when { s < 1e-6 -> "${g(s * 1e9)} billionths of a second"; s < 1e-3 -> "${g(s * 1e6)} millionths of a second"; s < 1 -> "${g(s * 1000)} thousandths of a second"; s < 90 -> "${g(s)} seconds"; s < 5400 -> "${g(s / 60)} minutes"; s < 129600 -> "${g(s / 3600)} hours"; s < 5.2e7 -> "${g(s / 86400)} days"; else -> "${big(s / 31557600)} years" }
    fun feet(m: Double) = "${n(m * 3.28084)} ft"; fun miles(m: Double) = "${g(m / 1609.344)} miles"
}

/** A card: what something is, in plain words. */
class Card(val id: String, val name: String, val sub: String, val text: String)
object Words {
    val parts = listOf(
        Card("pipe", "Beam pipe", "2.3 inches wide", "The protons travel here, in a better vacuum than the space around the International Space Station. The two beams cross at the very middle, in a spot thinner than a hair. In the center the pipe is made of beryllium, a light metal that particles slip through almost untouched."),
        Card("tracker", "Silicon tracker", "15,148 silicon panels", "Thin panels of silicon, like the chip in a camera. A charged particle leaves a dot in each layer it crosses, good to a few hundredths of a millimeter. Join the dots and you have its track. How much the track bends tells you its momentum. The panels you see here are at their true positions, read out of CERN's own collision files."),
        Card("ecal", "Crystal wall (ECAL)", "75,848 crystals", "Crystals of lead tungstate, as clear as glass and heavier than steel. An electron or a photon stops here and gives up all its energy as a flash of light. The flash is the measurement."),
        Card("hcal", "Brass wall (HCAL)", "Brass and plastic", "Layers of brass and glowing plastic that stop protons, neutrons and pions. Some of the brass came from old Russian navy shells."),
        Card("coil", "The magnet", "3.8 tesla, 43 ft long", "A superconducting coil kept at 452 degrees below zero Fahrenheit. Its field is about 100,000 times Earth's. It's what makes the tracks bend. The M in CMS stands for muon, the S for solenoid, which is this."),
        Card("yoke", "Iron yoke", "12,500 tons of steel", "The red iron guides the magnet's field back around. It also stops almost everything, so what comes out the other side is nearly always a muon. It holds more iron than the Eiffel Tower."),
        Card("muon", "Muon chambers", "Gas-filled boxes between the iron", "The last layer. Only muons get this far. They cross all that iron and leave a mark in each station. The chambers you see are at their true positions from CERN's files. The few that never appear in the collisions in this game are left out."),
        Card("disk", "Endcaps", "Three iron disks on each end", "They close the ends like lids, so particles flying nearly along the beam get caught too. For repairs they roll apart on air pads."),
        Card("hf", "Forward calorimeter", "37 ft from the collision", "Steel with quartz fibers running through it. It catches what flies out almost straight along the beam, where the radiation is the worst."))
    val part = parts.associateBy { it.id }
    val tunnel = listOf(
        Card("dipole", "Bending magnet", "One of 1,232. 49 ft long, 35 tons", "These blue tubes bend the beam around the circle. Inside are two pipes, one for each direction, wrapped in superconducting cable carrying up to 11,850 amps. They sit in liquid helium at 456 degrees below zero Fahrenheit, colder than empty space."),
        Card("quad", "Focusing magnet", "392 main ones", "Protons push each other apart, and the beam would spread and be lost. These squeeze it back. One kind squeezes it flat from the sides, the next from top and bottom. Take turns and the whole beam stays thin."),
        Card("qrl", "Helium line", "It runs beside the magnets", "This silver pipe carries the cold. The whole ring holds about 120 tons of helium."),
        Card("warm", "Straight section", "Eight in the ring", "No bending here. The straights hold the experiments, the cavities that push the protons, and the gear that cleans the beam and throws it away at the end."))
    val spots = listOf(
        Card("ATLAS", "ATLAS", "Point 1. The biggest detector", "150 ft long and 82 ft across, in a cavern under Meyrin. With CMS it found the Higgs boson in 2012. Two separate teams, so each could check the other."),
        Card("ALICE", "ALICE", "Point 2. It studies the early universe", "For a few weeks a year the ring smashes lead instead of protons. ALICE looks at the drop of liquid they melt into, the stuff that filled the universe in its first millionths of a second."),
        Card("CMS", "CMS", "Point 5. The one you can go inside", "It weighs 14,000 tons. It was built up top in slices and lowered 300 ft down a shaft. Every recorded collision in this game comes from here."),
        Card("LHCb", "LHCb", "Point 8. Why is there anything at all?", "It looks at bottom quarks to find out why matter won over antimatter. It's built on one side only, because that's where bottom quarks fly."))
    val rings = mapOf("LHC" to "16.6 miles around. 450 GeV to 6.8 TeV", "SPS" to "4.3 miles. 26 to 450 GeV", "PS" to "2,060 ft. Running since 1959. 2 to 26 GeV", "Booster" to "Four small rings, stacked. To 2 GeV", "Linac 4" to "Where it starts: a bottle of hydrogen")

    val particles = listOf(
        Card("u", "Up and down quarks", "2.2 and 4.7 MeV. Matter", "Three of them make a proton or a neutron. They're never seen alone. Pull them apart and the energy you spend makes new quarks."),
        Card("g", "Gluon", "No mass. Force", "It holds quarks together. Most of your weight is the energy of gluons and quarks buzzing inside protons and neutrons, not the quarks' own mass."),
        Card("c", "Strange, charm and bottom quarks", "93 MeV, 1.27 GeV, 4.18 GeV. Matter", "Heavier copies that fall apart in a flash. Charm was found in 1974 in the J/psi, bottom in 1977 in the upsilon. You can find both in the Hunt."),
        Card("t", "Top quark", "172.6 GeV. Matter", "As heavy as an atom of tungsten, and gone in less than a trillionth of a trillionth of a second. Found in 1995 at Fermilab, near Chicago."),
        Card("e", "Electron", "0.511 MeV. Matter", "The outer part of every atom. All of chemistry and electricity is electrons."),
        Card("mu", "Muon", "105.7 MeV. Matter", "A heavy electron that lives two millionths of a second. About one passes through your hand every second, made by cosmic rays high in the sky."),
        Card("tau", "Tau", "1,777 MeV. Matter", "The heaviest of the three, seventeen times the muon."),
        Card("nu", "Neutrinos", "Almost no mass. Matter", "About a hundred trillion pass through you each second and don't notice. In the detector they show up only as missing energy."),
        Card("ph", "Photon", "No mass. Force", "Light. It carries electricity and magnetism."),
        Card("w", "W boson", "80.4 GeV. Force", "It changes one kind of particle into another. Without it the Sun couldn't burn. Found at CERN in 1983."),
        Card("z", "Z boson", "91.19 GeV. Force", "The W's neutral partner, found the same year. So well known that CMS uses it to set its rulers."),
        Card("h", "Higgs boson", "125.2 GeV", "A ripple in a field that fills all of space. Particles that catch on the field have mass, and those that don't fly at the speed of light. Predicted in 1964, found on July 4, 2012."))
    val asks = listOf(
        "Could it make a black hole that eats the Earth?" to "No. Cosmic rays have hit the Earth, the Moon and every star with more energy than this for billions of years, and they're all still here. Some theories allowed tiny black holes that would vanish at once. CMS looked for them and found none.",
        "How close to light speed do the protons get?" to "At 6.8 TeV they go 99.999999 percent of it. They're slower than light by about 6 mph. Getting them from 450 GeV to 6.8 TeV makes them 15 times more energetic and only about 1,450 mph faster.",
        "How much energy is one collision?" to "13.6 TeV, about two millionths of a joule. That's roughly a dozen flying mosquitoes, but packed into a space a trillion times smaller than one. That's the trick: not a lot of energy, but all of it in one spot.",
        "How much is in the whole beam?" to "About 400 million joules, like a freight train at full speed, in a beam thinner than a pencil lead. At the end it's steered into a 26 ft block of graphite.",
        "Did anybody ever see a Higgs boson?" to "Not directly. It falls apart in about a tenth of a billionth of a trillionth of a second. What you see is what it turned into. You add those pieces back together, and if the mass keeps landing at 125 GeV, something was there.",
        "So is any one of these collisions really a Higgs?" to "Nobody can say for sure. Four leptons can add up to 125 GeV by accident. That's why they're called candidates. What counts is the bump: more of them in one place than accident allows. CMS waited until the odds of a fluke were about one in 3.5 million.",
        "Why is it underground?" to "It was cheaper to dig than to buy 17 miles of land, and the rock blocks radiation. The tunnel was dug in the 1980s for an earlier machine called LEP.",
        "What is it still looking for?" to "What dark matter is. Why there's more matter than antimatter. Why gravity is so weak. And what happens when two Higgs bosons appear at once, which would tell us whether empty space is stable.",
        "Is it running right now?" to "No. The beams went off at the end of June 2026 so the ring can be rebuilt to make many more collisions. It's due back around the middle of 2030.")
    val real = "Real: the ${'$'}N recorded collisions, with their run numbers and times. The 64,000 muon pairs, 7,600 electron pairs and 278 four-lepton collisions in the Hunt. The places of the silicon panels and muon chambers. The land, the lake, and the paths of the rings. The numbers for energy, speed, magnets and rates.\n\nWorked out by the game: how each track bends. It uses the real magnet's strength, and it lands within about a centimeter of where CMS measured the real tracks.\n\nMade up: collisions marked Simulated. They follow the right masses and energies with simple recipes, not CERN's own simulation. The detector's iron and brass are simplified shapes at their true sizes. The steering and squeezing in Beams is a game. The real thing is done by computers and takes hours.\n\nNot live: the machine is off until about 2030."
}
