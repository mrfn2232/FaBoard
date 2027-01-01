package ir.parsvoice.ime;
final class VoiceWordsTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){
        VoiceWords v=VoiceWords.defaults();
        check(v.apply("فایل اکسل، میتینگ یونیورسیتی و کامپیوتر").equals("فایل Excel، Meeting University و کامپیوتر"),"default exact substitutions");
        check(v.apply("اکسلها اکسل2 پساکسل اکسل").equals("اکسلها اکسل2 پساکسل Excel"),"never substring");
        check(v.apply("سکول استیودنت و اتوکد، گیت هاب").equals("School student و AutoCAD، GitHub"),"new everyday and engineering aliases");
        check(v.apply("پی دی اف، پی‌دی‌اف، پی.دی اف").equals("PDF، PDF، پی.دی اف"),"phrase exact boundary");
        check(v.apply("گیت\nهاب").equals("گیت\nهاب"),"no crossing lines");
        check(v.put("كامپيوتر","Computer"),"custom word normalized");
        check(v.apply("کامپیوتر!").equals("Computer!"),"custom");
        check(!v.put("test","Test")&&!v.put("سلام","abc$"),"validation");
        v.remove("اکسل");VoiceWords copy=VoiceWords.decode(v.encode());
        check(copy.apply("اکسل کامپیوتر").equals("اکسل Computer"),"saved deletion and custom entry");
        check(copy.apply("I am going by bus").equals("I am going by bus"),"preserve English");
        VoiceWords migration=VoiceWords.decode("V1\nیونیورسیتی\tUNI\nکامپیوتر\tComputer\nمیتینگ\tMeeting\n");
        check(migration.apply("اکسل یونیورسیتی کامپیوتر سکول").equals("اکسل UNI Computer School"),"migration keeps deleted/edited and new defaults");
        migration.remove("سکول");check(VoiceWords.decode(migration.encode()).apply("سکول").equals("سکول"),"new built-in opt-out persists");
        check(VoiceWords.defaultCount()>500,"large curated dictionary");
        System.out.println("PASS mixed voice lexicon: "+VoiceWords.defaultCount()+" exact aliases");
    }
}
