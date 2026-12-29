// SPDX-License-Identifier: GPL-3.0-or-later
package ir.parsvoice.ime;

import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/** Offline word prediction and geometric glide recognition; independent of Android for tests. */
final class Lexicon {
    static final class Pt {
        final float x,y;
        Pt(float x,float y){this.x=x;this.y=y;}
        float dist2(Pt p){float dx=x-p.x,dy=y-p.y;return dx*dx+dy*dy;}
    }
    static final class Word {
        final String text, form;
        final float prior;final long mask;
        Word(String text,long frequency){this.text=text;form=normalize(text);prior=(float)Math.log(Math.max(1,frequency));mask=letterMask(form);}
    }
    private final List<Word> words;
    private final Map<Character,List<Word>> first=new HashMap<>();
    private final Map<String,Word> exact=new HashMap<>();
    private final Map<Integer,List<Word>> lengths=new HashMap<>();
    private final LinkedHashMap<String,List<Correction>> correctionCache=new LinkedHashMap<String,List<Correction>>(64,.75f,true){private static final long serialVersionUID=1L;protected boolean removeEldestEntry(Map.Entry<String,List<Correction>> e){return size()>80;}};
    Lexicon(InputStream in) throws IOException {
        words=new ArrayList<>();
        try(BufferedReader r=new BufferedReader(new InputStreamReader(new GZIPInputStream(in),"UTF-8"))){
            String line;
            while((line=r.readLine())!=null){
                String[] a=line.split("\t",2);if(a.length!=2)continue;
                try{
                    Word w=new Word(a[0],Long.parseLong(a[1]));
                    if(w.form.isEmpty()||exact.containsKey(w.form))continue;
                    words.add(w);exact.put(w.form,w);
                    first.computeIfAbsent(w.form.charAt(0),k->new ArrayList<>()).add(w);
                    lengths.computeIfAbsent(w.form.length(),k->new ArrayList<>()).add(w);
                }catch(NumberFormatException ignored){}
            }
        }
    }
    static String normalize(String s){
        return s.toLowerCase(Locale.ROOT).replace('ي','ی').replace('ى','ی').replace('ك','ک')
            .replace('أ','ا').replace('إ','ا').replace('ٱ','ا').replace('ؤ','و').replace('ئ','ی')
            .replace('ة','ه').replace("‌","").replace("'","").replaceAll("[\u064B-\u065F\u0670\u06D6-\u06ED]","");
    }
    static String pathForm(String s){
        // آ occupies a long-press popup on the ا key.
        return normalize(s).replace('آ','ا');
    }
    String canonical(String text){Word w=exact.get(normalize(text));return w==null?null:w.text;}
    boolean contains(String s){return exact.containsKey(normalize(s));}
    List<String> prefixOnly(String prefix,int max){
        if(prefix==null || prefix.isEmpty() || max<1)return Collections.emptyList();
        String p=normalize(prefix);if(p.isEmpty())return Collections.emptyList();
        LinkedHashSet<String> out=new LinkedHashSet<>();
        out.add(prefix);List<Word> bucket=first.get(p.charAt(0));
        if(bucket!=null)for(Word w:bucket){
            if(w.form.startsWith(p)&&!w.form.equals(p)){out.add(matchCase(prefix,w.text));if(out.size()>=max)break;}
        }
        return new ArrayList<>(out).subList(0,Math.min(max,out.size()));
    }
    List<String> suggest(String prefix,int max){
        LinkedHashSet<String> out=new LinkedHashSet<>(prefixOnly(prefix,max));
        if(prefix!=null&&out.size()<max&&prefix.length()>=3)for(String s:corrections(prefix,max-out.size()))out.add(s);
        return new ArrayList<>(out).subList(0,Math.min(max,out.size()));
    }
    static final class Correction {
        final String text;final float distance,prior,score;
        Correction(String text,float distance,float prior,float score){this.text=text;this.distance=distance;this.prior=prior;this.score=score;}
    }
    private static final Map<Character,Pt> KEY_POS=positions();
    private static final int[] KEY_INDEX=new int[65536];
    private static final float[][] KEY_COST=keyCosts();
    private static Map<Character,Pt> positions(){
        Map<Character,Pt> out=new HashMap<>();
        for(String[] rows:new String[][]{{"ضصثقفغعهخحج","شسیبلاتنمکگ","ظطژزرذدپوچ"},{"qwertyuiop","asdfghjkl","zxcvbnm"}}){
            int top=rows[0].length();for(int y=0;y<rows.length;y++)for(int x=0;x<rows[y].length();x++)
                out.put(rows[y].charAt(x),new Pt(x+(top-rows[y].length())/2f,y));
        }
        out.put('آ',out.get('ا'));return out;
    }
    private static float[][] keyCosts(){
        List<Character> chars=new ArrayList<>(KEY_POS.keySet());float[][] cost=new float[chars.size()+1][chars.size()+1];
        for(int i=0;i<chars.size();i++)KEY_INDEX[chars.get(i)]=i+1;
        for(int i=0;i<chars.size();i++)for(int j=0;j<chars.size();j++){
            char a=chars.get(i),b=chars.get(j);float value=1.13f;
            if(a==b)value=0;
            else if((a=='آ'&&b=='ا')||(a=='ا'&&b=='آ'))value=.55f;
            else if(KEY_POS.get(a).dist2(KEY_POS.get(b))<=2.30f)value=.62f;
            else for(String group:new String[]{"سصث","زذضظ","هح","تط","قغ"})if(group.indexOf(a)>=0&&group.indexOf(b)>=0){value=.92f;break;}
            cost[i+1][j+1]=value;
        }
        return cost;
    }
    private static float substitution(char a,char b){
        if(a==b)return 0;int i=KEY_INDEX[a],j=KEY_INDEX[b];return i!=0&&j!=0?KEY_COST[i][j]:1.13f;
    }
    private static long letterMask(String s){
        long mask=0;for(int i=0;i<s.length();i++)mask|=1L<<((s.charAt(i)*0x9e3779b9)>>>26);return mask;
    }
    /** At these short lengths threshold excludes two substitutions, so use a single-pass exact edit test. */
    static float oneEditDistance(String a,String b){
        int n=a.length(),m=b.length();
        if(n==m){
            int i=0;while(i<n&&a.charAt(i)==b.charAt(i))i++;
            if(i==n)return 0;
            int j=i+1;while(j<n&&a.charAt(j)==b.charAt(j))j++;
            if(j==n)return substitution(a.charAt(i),b.charAt(i));
            if(j==i+1&&a.charAt(i)==b.charAt(j)&&a.charAt(j)==b.charAt(i)&&a.regionMatches(j+1,b,j+1,n-j-1))return .75f;
            return 100f;
        }
        if(n>m)return oneEditDistance(b,a);
        if(m-n!=1)return 100f;
        int i=0;while(i<n&&a.charAt(i)==b.charAt(i))i++;
        if(!a.regionMatches(i,b,i+1,n-i))return 100f;
        return (i>0&&b.charAt(i)==b.charAt(i-1))||(i+1<m&&b.charAt(i)==b.charAt(i+1))?.85f:1f;
    }
    private static float distance(String a,String b,float[] older,float[] prev,float[] cur){
        int n=a.length(),m=b.length();
        for(int j=0;j<=m;j++)prev[j]=j;
        for(int i=1;i<=n;i++){
            cur[0]=i;char ac=a.charAt(i-1);
            for(int j=1;j<=m;j++){
                char bc=b.charAt(j-1);
                float del=(i>1&&a.charAt(i-2)==ac)?.85f:1f;
                float ins=(j>1&&b.charAt(j-2)==bc)?.85f:1f;
                float cost=Math.min(Math.min(prev[j]+del,cur[j-1]+ins),prev[j-1]+substitution(ac,bc));
                if(i>1&&j>1&&a.charAt(i-2)==bc&&ac==b.charAt(j-2))cost=Math.min(cost,older[j-2]+.75f);
                cur[j]=cost;
            }
            float[] temp=older;older=prev;prev=cur;cur=temp;
        }
        return prev[m];
    }
    synchronized List<Correction> rankedCorrections(String token,int max){
        String p=normalize(token);if(max<1||p.length()<3||p.length()>24||exact.containsKey(p))return Collections.emptyList();
        List<Correction> cached=correctionCache.get(p);
        if(cached==null){
            int n=p.length(),range=n>=7?2:1;float threshold=n<=4?1.13f:n<=6?1.55f:2.13f;
            ArrayList<Correction> best=new ArrayList<>();int arrays=n+range+1;long pMask=letterMask(p);int edits=n<=4?1:n<=6?2:3;
            float[] a=new float[arrays],b=new float[arrays],c=new float[arrays];
            for(int len=Math.max(2,n-range);len<=n+range;len++){
                List<Word> bucket=lengths.get(len);if(bucket==null)continue;
                for(Word w:bucket){
                    String f=w.form;
                    // A completely different start and end seldom belong to the same short word.
                    if(n<=5&&p.charAt(0)!=f.charAt(0)&&p.charAt(n-1)!=f.charAt(len-1)&&substitution(p.charAt(0),f.charAt(0))>.95f)continue;
                    if(Long.bitCount(pMask&~w.mask)>edits||Long.bitCount(w.mask&~pMask)>edits)continue;
                    float d=n<=4?oneEditDistance(p,f):distance(p,f,a,b,c);if(d>threshold||d<=0)continue;
                    float score=1.8f*d-.105f*w.prior;
                    if(p.charAt(0)!=f.charAt(0))score+=.06f;
                    best.add(new Correction(w.text,d,w.prior,score));
                }
            }
            best.sort(Comparator.comparingDouble(v->v.score));
            cached=new ArrayList<>(best.subList(0,Math.min(12,best.size())));correctionCache.put(p,cached);
        }
        ArrayList<Correction> out=new ArrayList<>();
        for(Correction v:cached){out.add(new Correction(matchCase(token,v.text),v.distance,v.prior,v.score));if(out.size()>=max)break;}
        return out;
    }
    List<String> corrections(String token,int max){
        ArrayList<String> out=new ArrayList<>();for(Correction v:rankedCorrections(token,max))out.add(v.text);return out;
    }
    static boolean confident(Correction best,Correction second,float marginBoost){
        if(best==null||best.prior<6.3f||best.distance>1.13f)return false;
        float margin=second==null?2f:second.score-best.score;
        return margin+marginBoost>.17f || (best.distance<=.63f&&best.prior>=10.5f&&margin+marginBoost>.06f);
    }
    static String matchCase(String input,String output){
        if(!input.isEmpty() && Character.isUpperCase(input.charAt(0)) && !output.isEmpty())
            return output.substring(0,1).toUpperCase(Locale.ROOT)+output.substring(1);
        return output;
    }
    private static final class Rank {
        final Word word;final float score;
        Rank(Word w,float s){word=w;score=s;}
    }
    private static float length(List<Pt> p) {
        float sum=0;for(int i=1;i<p.size();i++)sum+=(float)Math.sqrt(p.get(i).dist2(p.get(i-1)));return sum;
    }
    static List<Pt> resample(List<Pt> pts,int count){
        List<Pt> out=new ArrayList<>();if(pts.isEmpty())return out;
        float len=length(pts);
        if(len<0.0001f){for(int i=0;i<count;i++)out.add(pts.get(0));return out;}
        int j=1;float traveled=0;
        for(int i=0;i<count;i++){
            float want=len*i/(count-1);
            while(j<pts.size()-1 && traveled+(float)Math.sqrt(pts.get(j).dist2(pts.get(j-1)))<want){
                traveled+=(float)Math.sqrt(pts.get(j).dist2(pts.get(j-1)));j++;
            }
            Pt a=pts.get(j-1),b=pts.get(j);float seg=(float)Math.sqrt(a.dist2(b));
            float f=seg<0.0001f?0:Math.max(0,Math.min(1,(want-traveled)/seg));
            out.add(new Pt(a.x+f*(b.x-a.x),a.y+f*(b.y-a.y)));
        }
        return out;
    }
    /** Coordinates in key-width units. Compare path to the candidate word's key centers. */
    List<String> glide(List<Pt> motion,Map<Character,Pt> centers,String literal,int max){
        if(motion.size()<2 || max<1)return Collections.emptyList();
        float drawnLen=length(motion);if(drawnLen<0.6f)return Collections.emptyList();
        List<Pt> drawn=resample(motion,16);
        Pt start=drawn.get(0),end=drawn.get(drawn.size()-1);
        PriorityQueue<Rank> best=new PriorityQueue<>((a,b)->Float.compare(b.score,a.score));
        for(Word w:words){
            String form=w.form.replace('آ','ا');
            if(form.length()<2 || form.length()>22)continue;
            Pt p0=centers.get(form.charAt(0)),p1=centers.get(form.charAt(form.length()-1));
            if(p0==null||p1==null)continue;
            float s0=start.dist2(p0),s1=end.dist2(p1);
            if(s0>2.6f||s1>2.6f)continue;
            List<Pt> route=new ArrayList<>();char prev=0;boolean valid=true;
            for(int i=0;i<form.length();i++){
                char c=form.charAt(i);if(c==prev)continue;prev=c;
                Pt p=centers.get(c);if(p==null){valid=false;break;}route.add(p);
            }
            if(!valid||route.size()<2)continue;
            float routeLen=length(route);
            if(routeLen>drawnLen*2.0f+2 || drawnLen>routeLen*2.3f+2)continue;
            List<Pt> sampled=resample(route,16);
            float sum=0;for(int i=0;i<sampled.size();i++)sum+=drawn.get(i).dist2(sampled.get(i));
            float score=sum/16+0.22f*(s0+s1)+0.15f*Math.abs(routeLen-drawnLen)-0.075f*w.prior;
            if(form.equals(pathForm(literal)))score-=0.18f;
            Rank r=new Rank(w,score);
            if(best.size()<max+4)best.add(r);
            else if(score<best.peek().score){best.poll();best.add(r);}
        }
        ArrayList<Rank> ordered=new ArrayList<>(best);ordered.sort(Comparator.comparingDouble(r->r.score));
        ArrayList<String> out=new ArrayList<>();
        for(Rank r:ordered){if(!out.contains(r.word.text))out.add(r.word.text);if(out.size()>=max)break;}
        return out;
    }
}
