package com.gathin.tvhome;

import java.util.Calendar;

/**
 * Slovak name days (the civil calendar), offline. One string per month, days separated by '|', several names on a
 * day by ", ". An empty day is a public holiday with no name day (1 January, 1 May, 2 November, 25 December).
 * Checked day by day against a public Slovak name-day list (work notes, philips-oled818 branch).
 */
final class Meniny {
    private Meniny() {}

    static final String[] MONTHS = {
        "|Alexandra, Karina|Daniela|Drahoslav|Andrea|Antónia|Bohuslava|Severín|Alexej|Dáša|Malvína|Ernest|Rastislav"
            + "|Radovan|Dobroslav|Kristína|Nataša|Bohdana|Drahomíra, Mário|Dalibor|Vincent|Zora|Miloš|Timotej|Gejza"
            + "|Tamara|Bohuš|Alfonz|Gašpar|Ema|Emil",
        "Tatiana|Erika, Erik|Blažej|Veronika|Agáta|Dorota|Vanda|Zoja|Zdenko|Gabriela|Dezider|Perla|Arpád|Valentín"
            + "|Pravoslav|Ida, Liana|Miloslava|Jaromír|Vlasta|Lívia|Eleonóra|Etela|Roman, Romana|Matej"
            + "|Frederik, Frederika|Viktor|Alexander|Zlatica|Radomír",
        "Albín|Anežka|Bohumil, Bohumila|Kazimír|Fridrich|Radoslav, Radoslava|Tomáš|Alan, Alana|Františka"
            + "|Branislav, Bruno|Angela, Angelika|Gregor|Vlastimil|Matilda|Svetlana|Boleslav|Ľubica|Eduard|Jozef"
            + "|Víťazoslav, Klaudius|Blahoslav|Beňadik|Adrián|Gabriel|Marián|Emanuel|Alena|Soňa|Miroslav"
            + "|Vieroslava|Benjamín",
        "Hugo|Zita|Richard|Izidor|Miroslava|Irena|Zoltán|Albert|Milena|Igor|Július|Estera|Aleš|Justína|Fedor"
            + "|Dana, Danica|Rudolf, Rudolfa|Valér|Jela|Marcel|Ervín|Slavomír|Vojtech|Juraj|Marek|Jaroslava|Jaroslav"
            + "|Jarmila|Lea|Anastázia",
        "|Žigmund|Galina, Timea|Florián|Lesana, Lesia|Hermína|Monika|Ingrida|Roland|Viktória|Blažena|Pankrác"
            + "|Servác|Bonifác|Žofia, Sofia|Svetozár|Gizela|Viola|Gertrúda|Bernard|Zina|Júlia"
            + "|Želmíra|Ela|Urban|Dušan|Iveta|Viliam|Vilma|Ferdinand|Petrana, Petronela",
        "Žaneta|Xénia, Oxana|Karolína|Lenka|Laura|Norbert|Róbert|Medard|Stanislava|Margaréta, Gréta"
            + "|Dobroslava|Zlatko|Anton|Vasil|Vít|Blanka, Bianka|Adolf|Vratislav|Alfréd|Valéria|Alojz|Paulína"
            + "|Sidónia|Ján|Olívia, Tadeáš|Adriána|Ladislav, Ladislava|Beáta|Peter, Pavol, Petra|Melánia",
        "Diana|Berta|Miloslav|Prokop|Cyril, Metod|Patrik, Patrícia|Oliver|Ivan|Lujza|Amália|Milota|Nina|Margita"
            + "|Kamil|Henrich|Drahomír, Rút|Bohuslav|Kamila|Dušana|Iľja, Eliáš|Daniel|Magdaléna|Oľga|Vladimír"
            + "|Jakub|Anna, Hana, Anita|Božena|Krištof|Marta|Libuša|Ignác",
        "Božidara|Gustáv|Jerguš|Dominik, Dominika|Hortenzia|Jozefína|Štefánia|Oskar|Ľubomíra|Vavrinec|Zuzana"
            + "|Darina|Ľubomír|Mojmír|Marcela|Leonard|Milica|Elena, Helena|Lýdia|Anabela|Jana|Tichomír"
            + "|Filip|Bartolomej|Ľudovít|Samuel|Silvia|Augustín|Nikola, Nikolaj|Ružena|Nora",
        "Drahoslava|Linda, Rebeka|Belo|Rozália|Regína|Alica|Marianna|Miriama|Martina|Oleg|Bystrík|Mária, Marlena"
            + "|Ctibor|Ľudomil|Jolana|Ľudmila|Olympia|Eugénia|Konštantín|Ľuboslav, Ľuboslava|Matúš|Móric|Zdenka"
            + "|Ľuboš, Ľubor|Vladislav, Vladislava|Edita|Cyprián|Václav|Michal, Michaela|Jarolím",
        "Arnold|Levoslav|Stela|František|Viera|Natália|Eliška|Brigita|Dionýz|Slavomíra|Valentína|Maximilián"
            + "|Koloman|Boris|Terézia|Vladimíra|Hedviga|Lukáš|Kristián|Vendelín|Uršuľa|Sergej|Alojzia|Kvetoslava"
            + "|Aurel|Demeter|Sabína|Dobromila|Klára|Šimon, Simona|Aurélia",
        "Denis, Denisa||Hubert|Karol|Imrich|Renáta|René|Bohumír|Teodor|Tibor|Martin, Maroš|Svätopluk|Stanislav"
            + "|Irma|Leopold|Agnesa|Klaudia|Eugen|Alžbeta|Félix|Elvíra|Cecília|Klement|Emília|Katarína|Kornel"
            + "|Milan|Henrieta|Vratko|Ondrej, Andrej",
        "Edmund|Bibiána|Oldrich|Barbora, Barbara|Oto|Mikuláš|Ambróz|Marína|Izabela|Radúz|Hilda|Otília|Lucia"
            + "|Branislava, Bronislava|Ivica|Albína|Kornélia|Sláva, Slávka|Judita|Dagmara|Bohdan|Adela|Nadežda"
            + "|Adam, Eva||Štefan|Filoména|Ivana, Ivona|Milada|Dávid|Silvester",
    };

    /** The names for a day, month 1 to 12; empty on a holiday without a name day or a date that does not exist. */
    static String forDate(int month, int day) {
        if (month < 1 || month > 12 || day < 1) return "";
        String[] days = MONTHS[month - 1].split("\\|", -1);
        return day <= days.length ? days[day - 1] : "";
    }

    /** What the calendar shows on the days with no name day. */
    static String holiday(int month, int day) {
        if (month == 1 && day == 1) return "Nový rok";
        if (month == 5 && day == 1) return "Sviatok práce";
        if (month == 11 && day == 2) return "Pamiatka zosnulých";
        if (month == 12 && day == 25) return "1. sviatok vianočný";
        return "";
    }

    static String today() {
        Calendar now = Calendar.getInstance();
        return forDate(now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH));
    }
}
