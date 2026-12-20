package in.nazarcheck.app;

import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;

final class Engine {
    final Map<String,List<String[]>> list=new HashMap<>();
    int keys,certs,domains;
    static class Family {
        final String name,kind;
        final Set<String> packages=new LinkedHashSet<>(),signers=new HashSet<>(),hosts=new HashSet<>();
        Family(String label,String k){name=label;kind=k;}
        String type(){
            switch(kind){
                case "T":return "Targeted spyware";
                case "R":return "Remote support";
                case "W":return "Monitoring";
                default:return "Stalkerware";
            }
        }
        String counts(){return packages.size()+" IDs   /   "+signers.size()+" signers   /   "+hosts.size()+" hosts";}
        boolean matches(App app){
            return packages.contains(app.id)||!Collections.disjoint(signers,app.sha1)||!Collections.disjoint(signers,app.sha256);
        }
    }
    final Map<String,Family> families=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    void add(String[] a){
        String id=a[0]+a[1];
        if(!list.containsKey(id)){
            if(a[0].equals("C"))certs++;else if(a[0].equals("D"))domains++;else keys++;
            list.put(id,new ArrayList<>());
        }
        list.get(id).add(a);
        Family f=families.computeIfAbsent(a[3],k->new Family(k,a[2]));
        (a[0].equals("P")?f.packages:a[0].equals("C")?f.signers:f.hosts).add(a[1]);
    }

    Engine(InputStream stream) throws IOException {
        try(BufferedReader in=new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))){
            String line;
            while ((line=in.readLine())!=null) {
                String[] a=line.split("\t");
                if(a.length!=4)throw new IOException("Indicator format");
                add(a);
            }
            for(Map.Entry<String,String> e:support.entrySet())add(new String[]{"P",e.getKey(),"R",e.getValue()});
            add(new String[]{"P","com.sand.airdroidkidp","W","AirDroid Parental Control"});
            if(keys==0 || certs==0)throw new IOException("Empty indicators");
        }
    }
    static String hash(byte[] data,String algo) {
        try{
            byte[] h=MessageDigest.getInstance(algo).digest(data);
            StringBuilder b=new StringBuilder();
            String digits="0123456789ABCDEF";
            for(byte i:h)b.append(digits.charAt((i>>4)&15)).append(digits.charAt(i&15));
            return b.toString();
        }catch(Exception e){throw new IllegalStateException(e);}
    }
    static String time(long t) {
        return t<=0?"Unavailable":new SimpleDateFormat("dd MMM yyyy, h:mm a z",Locale.ENGLISH).format(new Date(t));
    }
    static String clean(String value){
        if(value==null)return "";
        String s=value.replaceAll("[\\p{Cc}\\p{Cf}\\p{Zl}\\p{Zp}]"," ").trim();
        return s.length()>100?s.substring(0,100)+"…":s;
    }
    static class App {
        String name="",id="",launcherName="",version="",installer="Unavailable",initiator="Unavailable",origin="Unspecified";
        long first,last;
        int priority;
        boolean vault;
        String role="",tip="",missing="";
        boolean system,off,noIcon,launcherKnown=true,net,changed,fresh,partial;
        Set<String> granted=new LinkedHashSet<>(), requested=new LinkedHashSet<>(),
            special=new LinkedHashSet<>(),declared=new LinkedHashSet<>(),sha1=new LinkedHashSet<>(),
            sha256=new LinkedHashSet<>(),hits=new LinkedHashSet<>(),reasons=new LinkedHashSet<>();
        String level(){return new String[]{vault?"Vault":"Listed","Monitoring","Priority"}[priority];}
        String summary(){
            if(role.equals("Parent app"))return "Parent app • Manages a linked device";
            if(role.equals("Child app"))return "Child app • Designed for the supervised device";
            if(role.equals("Photo vault"))return "Photo vault • Private media storage";
            if(role.equals("Remote support"))return "Remote assistance • Check pairing";
            if(!hits.isEmpty())return hits.iterator().next();
            if(!reasons.isEmpty())return reasons.iterator().next();
            if(!special.isEmpty())return String.join(" · ",special);
            if(!granted.isEmpty())return String.join(" · ",granted);
            return off?"Disabled":noIcon?"No launcher entry":"No monitoring flag";
        }
        String identity(){return digest(id+"|"+first);}
        String state(){return digest(name+"|"+launcherName+"|"+new TreeSet<>(special)+"|"+new TreeSet<>(granted)+"|"+noIcon+"|"+off+"|"+new TreeSet<>(sha256));}
        String digest(String s){return hash(s.getBytes(StandardCharsets.UTF_8),"SHA-256");}
        String launcher(){return !launcherKnown?"Unknown":noIcon?"No active launcher entry":launcherName.isEmpty()?"Entry found":launcherName;}
        String details(){
            return name+"\n"+id+"\n"+level()+"  •  "+(system?"System":"User app")+"  •  "+(off?"Disabled":"Enabled")+
            "\nLauncher    "+launcher()+"\nVersion    "+version+"\nInstalled    "+time(first)+"\nUpdated    "+time(last)+
            "\nInstaller    "+installer+"\nInitiating package    "+initiator+"\nSource type    "+origin+
            "\nRole    "+role+"\nGuidance    "+tip+"\nMatches    "+join(hits)+"\nReview reasons    "+join(reasons)+"\nSpecial access observed    "+join(special)+
            "\nPermission flags granted    "+join(granted)+"\nRequested without grant    "+join(requested)+
            "\nDeclarations only    "+join(declared)+"\nInternet permission    "+(net?"Granted":"Not observed")+
            "\nCurrent signing SHA-256    "+join(sha256)+"\nCurrent signing SHA-1    "+join(sha1)+
            (partial?"\nSome checks unavailable.":"")+(fresh?"\nNew since last scan.":changed?"\nAccess, label, signer or app state changed.":"")+"\n";
        }
    }
    static String join(Collection<String> items){return items.isEmpty()?"None observed":String.join(", ",items);}
    boolean match(App a,String key){
        List<String[]> rows=list.get(key);
        boolean high=false;
        if(rows!=null)for(String[] row:rows){
            boolean s=row[2].equals("S")||row[2].equals("T");
            a.hits.add(row[3]+" • "+(row[2].equals("T")?"targeted spyware":s?"stalkerware":row[2].equals("R")?"remote support":"monitoring")+" list, "+(key.startsWith("P")?"package":"signer"));
            high|=s;
        }
        return high;
    }
    static final Map<String,String> support=new LinkedHashMap<>();
    static final Set<String> vaults=new HashSet<>(Arrays.asList(
        "com.hideitpro","com.lw.hideitproaudiomanager","com.iswiftapptechnolab.audiomanagerplus",
        "com.audiomanager.lock.hide.photos.videos","com.jimajinjin.audiomanagervault.secretvault"));
    static {
        support.put("com.anydesk.anydeskandroid","AnyDesk");
        support.put("com.teamviewer.quicksupport.market","TeamViewer QuickSupport");
        support.put("com.teamviewer.host.market","TeamViewer Host");
        support.put("com.sand.airsos","AirDroid Remote Support");
        support.put("com.sand.remotesupportaddon","AirDroid Control Add-on");
    }
    void evaluate(App a){
        a.hits.clear();a.reasons.clear();a.role="";a.tip="";a.priority=0;
        boolean strong=match(a,"P"+a.id);
        for(String cert:a.sha1)strong|=match(a,"C"+cert);
        for(String cert:a.sha256)strong|=match(a,"C"+cert);
        a.vault=vaults.contains(a.id);
        boolean hidden=a.launcherKnown&&a.noIcon;
        boolean access=a.special.contains("Accessibility"),admin=a.special.contains("Device admin"),
            notifications=a.special.contains("Notification access");
        boolean active=access||admin||notifications;
        boolean bg=a.granted.contains("Background location");
        boolean sms=a.granted.contains("Read SMS")||a.granted.contains("Receive SMS")||a.granted.contains("Call history");
        boolean mic=a.granted.contains("Microphone"),camera=a.granted.contains("Camera");
        boolean capture=mic||camera||bg||sms;
        boolean invisible=hidden&&(active||a.net&&capture);
        boolean control=a.net&&(access&&(admin||notifications||sms||bg||mic&&camera)||
            admin&&(notifications||bg&&(mic||camera))||
            notifications&&bg&&(mic||camera||sms));
        boolean suspect=!a.off&&!a.system&&(invisible||control);
        boolean parent="com.pinaidea.pinaguardian.parent".equals(a.id)||"com.sand.airdroidkidp".equals(a.id);
        boolean child="com.pinaidea.pinaguardian.child".equals(a.id);
        boolean remote=support.containsKey(a.id);
        if(strong&&a.hits.toString().contains("Mrecorder •")){
            a.role="Mrecorder match";
            a.tip="A known Mrecorder identifier was found. Check the installed name, installer and signing certificate, even if the app has a different label. A match does not establish who installed it or whether a recording was sent.";
        }else if(strong){
            a.role="Spyware list match";
            a.tip="The package or signing certificate matches a public spyware record. Confirm the identity and access before acting. A shared signing key can match multiple apps.";
        }else if(parent){
            a.role="Parent app";
            a.tip="This package is for managing a linked device. Its presence alone does not show someone is watching this phone. If you did not set it up, verify the installer and review linked devices from a trusted device.";
        }else if(child){
            a.role="Child app";
            a.tip="This package is intended for the device being supervised. Check whether you agreed to supervision. Review Accessibility, device admin, microphone, camera and location. A package match cannot confirm a live connection.";
        }else if(remote){
            a.role="Remote support";
            a.tip="This tool can support remote assistance. Check for unexpected pairing, unattended access and enabled Accessibility services. Installation alone does not mean a session is active.";
        }else if(!a.hits.isEmpty()){
            a.role="Monitoring tool";
            a.tip="The package or signer is associated with monitoring or location sharing. If unexpected, verify the account and who is authorised to view this device.";
        }
        if(suspect){
            if(a.role.isEmpty())a.role=hidden?"Hidden access":"Combined access";
            if(invisible)a.reasons.add("No launcher entry with "+(active?"special access":"internet and sensitive access"));
            if(control)a.reasons.add("Multiple monitoring capabilities with internet access");
            if(active)a.reasons.add("Enabled access • "+String.join(", ",a.special));
            if(capture)a.reasons.add("Granted • "+String.join(", ",a.granted));
            if(a.tip.isEmpty())a.tip="Check whether you recognise this app and enabled these features. Verify recent use in Android privacy settings. A legitimate service may also need this combination.";
        }
        if(a.vault){
            a.reasons.add("The package matches a photo vault. It may store private media locally. This alone does not show remote access.");
            if(a.role.isEmpty()){a.role="Photo vault";a.tip="Verify that you recognise this vault. Removing it could erase its private files. NazarCheck does not open your media.";}
        }
        if(strong||suspect||child&&!a.off&&(active||bg||a.net&&(mic||camera)))a.priority=2;
        else if(!a.hits.isEmpty())a.priority=1;
        if(a.off&&a.priority>0)a.reasons.add("Disabled in this profile. The match describes the installed package.");
    }
}
