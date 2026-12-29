// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;
import java.net.URI;
public final class UpdatePolicyTest {
    static void ok(boolean value,String name){if(!value)throw new AssertionError(name);}
    public static void main(String[] args)throws Exception{
        ok(UpdatePolicy.newer("v2.1","2.0"),"minor upgrade");
        ok(UpdatePolicy.newer("v2.0.1","2.0"),"patch upgrade");
        ok(UpdatePolicy.newer("v2.10","2.9"),"numeric comparison");
        ok(UpdatePolicy.newer("v3.0","2.99.99"),"major upgrade");
        ok(!UpdatePolicy.newer("v2.0","2.0"),"same release");
        ok(!UpdatePolicy.newer("v2.0.0","2.0"),"equivalent release");
        ok(!UpdatePolicy.newer("v1.0.4","2.0"),"downgrade");
        for(String invalid:new String[]{"v2.0-beta","v2.01","v2.0/evil","v2.0?x","v02.1","v2","v2.0.0.1","","v2.99999999"})ok(!UpdatePolicy.tagValid(invalid),invalid);
        String tag="v2.1",name=UpdatePolicy.apkName(tag),url=UpdatePolicy.apkUrl(tag),digest="sha256:"+"a".repeat(64);
        ok(UpdatePolicy.validAsset(tag,name,url,34000000,digest),"good release");
        ok(!UpdatePolicy.validAsset(tag,"other.apk",url,34000000,digest),"wrong asset");
        ok(!UpdatePolicy.validAsset(tag,name,"https://evil.example/"+name,34000000,digest),"different origin");
        ok(!UpdatePolicy.validAsset(tag,name,url+"?x",34000000,digest),"URL parameters");
        ok(!UpdatePolicy.validAsset(tag,name,url,0,digest),"zero bytes");
        ok(!UpdatePolicy.validAsset(tag,name,url,UpdatePolicy.MAX_APK+1,digest),"excessive size");
        ok(!UpdatePolicy.validAsset(tag,name,url,1,"sha256:bad"),"invalid digest");
        ok(!UpdatePolicy.validAsset(tag,name,url,1,""),"missing digest");
        ok(UpdatePolicy.allowedRedirect(new URI("https://release-assets.githubusercontent.com/path?token=temporary")),"GitHub signed redirect");
        ok(UpdatePolicy.allowedRedirect(new URI("https://objects.githubusercontent.com/path")),"GitHub objects redirect");
        for(String bad:new String[]{"http://release-assets.githubusercontent.com/x","https://release-assets.githubusercontent.com.evil.example/x","https://evil.example/x","https://user@release-assets.githubusercontent.com/x","https://release-assets.githubusercontent.com:444/x","https://release-assets.githubusercontent.com/x#frag"})ok(!UpdatePolicy.allowedRedirect(new URI(bad)),bad);
        System.out.println("PASS: numeric stable tags, update/downgrade, exact asset origin/name, size/digest, HTTPS redirect allowlist.");
    }
}
