package ir.parsvoice.ime;
final class VoiceWordsTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){
        VoiceWords v=VoiceWords.defaults();
        check(v.apply("فایل اکسل، میتینگ یونیورسیتی و کامپیوتر").equals("فایل Excel، Meeting University و کامپیوتر"),"default exact substitutions");
        check(v.apply("اکسلها اکسل2 پساکسل اکسل").equals("اکسلها اکسل2 پساکسل Excel"),"never substring");
        check(v.put("كامپيوتر","Computer"),"custom word normalized");
        check(v.apply("کامپیوتر!").equals("Computer!"),"custom");
        check(!v.put("test","Test")&&!v.put("سلام","abc$"),"validation");
        v.remove("اکسل");VoiceWords copy=VoiceWords.decode(v.encode());
        check(copy.apply("اکسل کامپیوتر").equals("اکسل Computer"),"saved deletion and custom entry");
        check(copy.apply("I am going by bus").equals("I am going by bus"),"preserve English");
        System.out.println("PASS exact mixed voice substitutions");
    }
}
