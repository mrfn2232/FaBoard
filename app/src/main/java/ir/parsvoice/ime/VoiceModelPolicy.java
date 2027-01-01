// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

/** Selection is independent of keyboard layout; no network activity during dictation. */
final class VoiceModelPolicy {
    static final String LEGACY="en-fa", MIXED="fa-v2", SPANISH="es-v1";
    static String initial(boolean english,boolean spanishPreferred,boolean spanishReady){
        return spanishPreferred&&spanishReady?"es":english?"en":"fa";
    }
    static String next(String language,boolean spanishReady){
        if("fa".equals(language))return "en";
        if("en".equals(language)&&spanishReady)return "es";
        return "fa";
    }
    static String next(String language,boolean englishReady,boolean spanishReady){
        if("fa".equals(language)&&englishReady)return "en";
        if(!"es".equals(language)&&spanishReady)return "es";
        return "fa";
    }
    static boolean available(String language,boolean englishReady,boolean spanishReady){
        return "fa".equals(language)||("en".equals(language)&&englishReady)||("es".equals(language)&&spanishReady);
    }
    static String model(String language,boolean mixed){
        return "es".equals(language)?SPANISH:"fa".equals(language)&&mixed?MIXED:LEGACY;
    }
    static boolean detect(boolean requested,boolean mixed,String language){
        return requested&&!mixed&&!"es".equals(language);
    }
    static String label(String language){return "es".equals(language)?"ES":"en".equals(language)?"EN":"FA";}
}
