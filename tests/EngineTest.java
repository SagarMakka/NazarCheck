package in.nazarcheck.app;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;
import static in.nazarcheck.app.Engine.*;

public final class EngineTest{
 static int pass=0;
 static void check(boolean result,String label){
   if(!result)throw new AssertionError(label);
   System.out.println("PASS  "+label);pass++;
 }
 static App base(String id){App a=new App();a.id=id;a.name="Example";return a;}
 static ByteArrayInputStream txt(String value){return new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8));}
 public static void main(String[] args)throws Exception{
   Engine db=new Engine(new FileInputStream("assets/indicators.tsv"));
   check(db.keys==655&&db.certs==489&&db.domains==4795,"Bundled snapshot counts");
   App a=base("com.pinaidea.pinaguardian.child");db.evaluate(a);
   check(a.priority==1&&!a.hits.isEmpty(),"Known parental-control child ID is a review flag");
   a=base("com.pinaidea.pinaguardian.parent");db.evaluate(a);
   check(a.priority==1,"Parent app alone is not a critical finding");
   a=base("com.gu.activity");a.system=true;db.evaluate(a);
   check(a.priority==2,"NoviSpy ID is checked on system packages");
   a=base("test.renamed");a.sha256.add("3AC97735164824657B683E805133B1274B2DEDABF9FDD6AA9ACA31089D501E64");db.evaluate(a);
   check(a.priority==2,"Known SHA-256 signing fingerprint independent of label");
   a=base("test.renamed");a.sha1.add("31A6ECECD97CF39BC4126B8745CD94A7C30BF81C");db.evaluate(a);
   check(a.priority==2,"Known SHA-1 signing fingerprint independent of package");
   a=base("test.plugin");a.noIcon=true;db.evaluate(a);
   check(a.priority==0,"Missing launcher alone is not a spyware flag");
   a=base("test.camera");a.granted.add("Camera");a.net=true;db.evaluate(a);
   check(a.priority==0,"Visible camera application does not trigger by permission alone");
   a=base("test.unknown");a.noIcon=true;a.granted.add("Microphone");a.net=true;db.evaluate(a);
   check(a.priority==2&&a.hits.isEmpty(),"Unlisted app with microphone, network and no launcher");
   a=base("test.unknown");a.special.add("Accessibility");a.granted.add("Read SMS");a.net=true;db.evaluate(a);
   check(a.priority==2,"Unknown accessibility, SMS and network combination");
   a=base("test.request");a.requested.add("Camera");a.noIcon=true;a.net=true;db.evaluate(a);
   check(a.priority==0,"Ungranted permission stays separate");
   a=base("test.sys");a.system=true;a.noIcon=true;a.granted.add("Camera");a.net=true;db.evaluate(a);
   check(a.priority==0,"System components are not flagged for missing launcher");
   a=base("test.disabled");a.off=true;a.noIcon=true;a.granted.add("Microphone");a.net=true;db.evaluate(a);
   check(a.priority==0,"Disabled package is not treated as a concealed active app");
   String old=a.state();a.granted.add("Contacts");check(!old.equals(a.state()),"Grant change updates comparison fingerprint");
   old=a.identity();a.first=4;check(!old.equals(a.identity()),"Reinstall changes identity");
   check(clean("Name\n\u202eMore").equals("Name  More"),"Label control characters removed");
   LogCheck log=new LogCheck(db);
   log.read(txt("WEATHER4FREE.COM,weather4free.com,com.gu.activity\nexample.invalid"));
   check(log.hits.size()==2,"Host case folding, deduplication and package checks");
   log=new LogCheck(db);log.read(txt("weather4free.com.example.org log.example.com"));
   check(log.hits.isEmpty(),"Host substrings do not trigger");
   ByteArrayOutputStream output=new ByteArrayOutputStream();
   try(ZipOutputStream z=new ZipOutputStream(output)){
    z.putNextEntry(new ZipEntry("bugreport-test.txt"));z.write("com.gu.activity".getBytes("UTF-8"));z.closeEntry();
   }
   log=new LogCheck(db);log.read(new ByteArrayInputStream(output.toByteArray()));
   check(log.hits.size()==1,"Bug report ZIP stream");
   boolean rejected=false;try{new LogCheck(db).read(txt("text\0binary"));}catch(IOException e){rejected=true;}
   check(rejected,"Binary input rejected");
   Family mr=db.families.get("Mrecorder");
   check(mr.packages.size()==4&&mr.signers.size()==2&&mr.hosts.size()==14,"Mrecorder catalogue coverage");
   for(String pid:mr.packages){
     a=base(pid);a.name="Everyday app";db.evaluate(a);
     check(a.priority==2&&a.role.equals("Mrecorder match"),"Mrecorder ID with unrelated label");
   }
   for(String cert:mr.signers){
     a=base("test.other");a.sha1.add(cert);db.evaluate(a);
     check(a.priority==2&&mr.matches(a),"Mrecorder signer with changed package");
   }
   for(String host:mr.hosts){
     LogCheck lc=new LogCheck(db);lc.read(txt("2026-12-16,"+host+",blocked"));
     check(lc.hits.size()>=1&&lc.hits.toString().contains("Mrecorder"),"Mrecorder imported host "+(pass+1));
   }
   for(String pid:new String[]{"com.openai.chatgpt","in.amazon.mShop.android.shopping","com.msf.angelmobile","com.whatsapp","bank.example","com.google.android.apps.maps","test.visible"}){
     a=base(pid);a.net=true;
     java.util.Collections.addAll(a.granted,"Microphone","Camera","Contacts","Location","Photos","Call history","Read SMS","Background location");
     java.util.Collections.addAll(a.declared,"Overlay","Install packages","Notification listener","Accessibility service");
     db.evaluate(a);
     check(a.priority==0&&a.reasons.isEmpty(),"Ordinary grants do not flag "+pid);
     a.special.add("Accessibility");db.evaluate(a);
     check(a.priority==2,"Independent access signals still apply to "+pid);
   }
   a=base("com.hideitpro");a.net=true;a.granted.add("Camera");db.evaluate(a);
   check(a.vault&&a.priority==0,"Vault separated from monitoring alerts");
   a=base("test.audio");a.name="Audio Manager";db.evaluate(a);
   check(!a.vault&&a.priority==0,"Ordinary audio tool is not a vault by name");
   a=base("test.record");a.name="Mrecorder";db.evaluate(a);
   check(a.priority==0,"Name alone is not an indicator");
   a=base("com.pinaidea.pinaguardian.child");a.net=true;a.granted.add("Microphone");db.evaluate(a);
   check(a.priority==2&&a.role.equals("Child app"),"Child app with relevant access");
   a=base("com.pinaidea.pinaguardian.parent");a.net=true;a.granted.add("Microphone");db.evaluate(a);
   check(a.priority==1&&a.role.equals("Parent app"),"Parent role stays distinct");
   a=base("com.anydesk.anydeskandroid");db.evaluate(a);
   check(a.priority==1&&a.role.equals("Remote support"),"Remote support is informational");
   a=base("test.watch");a.net=true;a.special.add("Notification access");db.evaluate(a);
   check(a.priority==0,"A single notification reader stays under special access");
   a.noIcon=true;db.evaluate(a);
   check(a.priority==2,"Hidden active notification reader remains a priority");
   System.out.println(pass+" checks passed");
 }
}
