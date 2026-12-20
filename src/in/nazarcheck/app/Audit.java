package in.nazarcheck.app;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import android.provider.Settings;
import android.view.accessibility.AccessibilityManager;
import java.util.*;
import static in.nazarcheck.app.Engine.*;

final class Audit {
    final Context ctx;
    final PackageManager pm;
    final Engine engine;
    final Map<String,Set<String>> access=new HashMap<>();
    final Map<String,String> launcher=new HashMap<>();
    final List<App> apps=new ArrayList<>();
    final Set<String> gaps=new LinkedHashSet<>();
    long done;
    boolean compared,launcherKnown=true;
    int partial,removed;
    static final Map<String,String> perms=new LinkedHashMap<>(),declarations=new LinkedHashMap<>();
    static {
        String[][] map={
          {"CAMERA","Camera"},{"RECORD_AUDIO","Microphone"},{"ACCESS_FINE_LOCATION","Precise location"},
          {"ACCESS_COARSE_LOCATION","Approx. location"},{"ACCESS_BACKGROUND_LOCATION","Background location"},
          {"READ_SMS","Read SMS"},{"RECEIVE_SMS","Receive SMS"},{"SEND_SMS","Send SMS"},{"READ_CALL_LOG","Call history"},
          {"WRITE_CALL_LOG","Edit call history"},{"READ_PHONE_STATE","Phone state"},{"READ_PHONE_NUMBERS","Phone numbers"},
          {"CALL_PHONE","Place calls"},{"READ_CONTACTS","Contacts"},{"READ_CALENDAR","Calendar"},
          {"READ_MEDIA_IMAGES","Photos"},{"READ_MEDIA_VIDEO","Videos"},{"READ_MEDIA_AUDIO","Audio files"},
          {"READ_MEDIA_VISUAL_USER_SELECTED","Selected media"},{"READ_EXTERNAL_STORAGE","Legacy storage"},
          {"BODY_SENSORS","Body sensors"},{"ACTIVITY_RECOGNITION","Activity"},{"BLUETOOTH_SCAN","Bluetooth scan"},
          {"NEARBY_WIFI_DEVICES","Nearby Wi-Fi"},{"CAPTURE_AUDIO_OUTPUT","Capture audio output"}};
        for(String[] p:map)perms.put("android.permission."+p[0],p[1]);
        String[][] decl={{"SYSTEM_ALERT_WINDOW","Overlay"},{"PACKAGE_USAGE_STATS","Usage access"},
          {"REQUEST_INSTALL_PACKAGES","Install packages"},{"MANAGE_EXTERNAL_STORAGE","All files"},
          {"RECEIVE_BOOT_COMPLETED","Start after boot"},{"FOREGROUND_SERVICE_MEDIA_PROJECTION","Screen capture service"},
          {"FOREGROUND_SERVICE_CAMERA","Camera service"},{"FOREGROUND_SERVICE_MICROPHONE","Microphone service"},
          {"REQUEST_IGNORE_BATTERY_OPTIMIZATIONS","Battery exemption"},{"QUERY_ALL_PACKAGES","App inventory"}};
        for(String[] p:decl)declarations.put("android.permission."+p[0],p[1]);
    }
    Audit(Context c,Engine e){ctx=c;pm=c.getPackageManager();engine=e;}
    void add(String pkg,String item){
        if(pkg==null)return;
        if(!access.containsKey(pkg))access.put(pkg,new LinkedHashSet<>());
        access.get(pkg).add(item);
    }
    void special(){
        try{
            DevicePolicyManager d=ctx.getSystemService(DevicePolicyManager.class);
            List<ComponentName> admins=d.getActiveAdmins();
            if(admins!=null)for(ComponentName c:admins)add(c.getPackageName(),"Device admin");
        }catch(Exception e){gaps.add("Device admin");}
        try{
            AccessibilityManager am=ctx.getSystemService(AccessibilityManager.class);
            for(AccessibilityServiceInfo s:am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK))
                add(s.getResolveInfo().serviceInfo.packageName,"Accessibility");
        }catch(Exception e){gaps.add("Accessibility");}
        for(String[] key:new String[][]{{"enabled_notification_listeners","Notification access"},
            {Settings.Secure.DEFAULT_INPUT_METHOD,"Default keyboard"},{Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,"Accessibility"},
            {"always_on_vpn_app","Always-on VPN"}}){
            try{
                String val=Settings.Secure.getString(ctx.getContentResolver(),key[0]);
                if(val!=null)for(String s:val.split(":")){
                    ComponentName c=ComponentName.unflattenFromString(s);
                    if(c!=null)add(c.getPackageName(),key[1]);
                    else if("always_on_vpn_app".equals(key[0]))add(s,key[1]);
                }
            }catch(Exception e){gaps.add(key[1]);}
        }
        try{
            Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            for(ResolveInfo res:pm.queryIntentActivities(i,0)){
                if(res.activityInfo==null)continue;
                String id=res.activityInfo.packageName;
                launcher.put(id,"");
                try{launcher.put(id,clean(res.loadLabel(pm).toString()));}catch(Exception ignored){}
            }
            if(launcher.isEmpty())throw new IllegalStateException();
        }catch(Exception ex){launcherKnown=false;gaps.add("Launcher entries");}
    }
    void source(App a){
        try{
            if(Build.VERSION.SDK_INT>=30){
                InstallSourceInfo info=pm.getInstallSourceInfo(a.id);
                if(info.getInstallingPackageName()!=null)a.installer=info.getInstallingPackageName();
                if(info.getInitiatingPackageName()!=null)a.initiator=info.getInitiatingPackageName();
                if(Build.VERSION.SDK_INT>=33)switch(info.getPackageSource()){
                    case 1:a.origin="Other";break;
                    case 2:a.origin="Store";break;
                    case 3:a.origin="Local file";break;
                    case 4:a.origin="Downloaded file";break;
                }
            }else{
                String x=pm.getInstallerPackageName(a.id);
                if(x!=null)a.installer=x;
            }
        }catch(Exception ignored){}
    }
    void fill(App a,ApplicationInfo ai){
        a.id=ai.packageName;a.name=a.id;
        a.system=(ai.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0;
        a.off=!ai.enabled;
        a.launcherKnown=launcherKnown;
        a.noIcon=launcherKnown&&!launcher.containsKey(a.id);
        if(launcher.containsKey(a.id))a.launcherName=launcher.get(a.id);
        if(access.containsKey(a.id))a.special.addAll(access.get(a.id));
        try{String label=clean(ai.loadLabel(pm).toString());if(!label.isEmpty())a.name=label;}catch(Exception ignored){}
        source(a);
        try{
            int flags=PackageManager.GET_PERMISSIONS|PackageManager.GET_SERVICES|
              (Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES);
            PackageInfo p=pm.getPackageInfo(a.id,flags);
            a.first=p.firstInstallTime;a.last=p.lastUpdateTime;a.version=clean(p.versionName);
            if(p.requestedPermissions!=null)for(int i=0;i<p.requestedPermissions.length;i++){
                String key=p.requestedPermissions[i];
                boolean yes=p.requestedPermissionsFlags!=null&&i<p.requestedPermissionsFlags.length&&
                    (p.requestedPermissionsFlags[i]&PackageInfo.REQUESTED_PERMISSION_GRANTED)!=0;
                if("android.permission.INTERNET".equals(key))a.net=yes;
                if(perms.containsKey(key))(yes?a.granted:a.requested).add(perms.get(key));
                if(declarations.containsKey(key))a.declared.add(declarations.get(key));
            }
            if(p.services!=null)for(ServiceInfo service:p.services){
                String k=service.permission;
                if("android.permission.BIND_ACCESSIBILITY_SERVICE".equals(k))a.declared.add("Accessibility service");
                if("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE".equals(k))a.declared.add("Notification listener");
                if("android.permission.BIND_VPN_SERVICE".equals(k))a.declared.add("VPN service");
                if("android.permission.BIND_INPUT_METHOD".equals(k))a.declared.add("Keyboard service");
            }
            Signature[] signs=Build.VERSION.SDK_INT>=28&&p.signingInfo!=null?p.signingInfo.getApkContentsSigners():p.signatures;
            if(signs!=null)for(Signature sig:signs){
                a.sha1.add(hash(sig.toByteArray(),"SHA-1"));a.sha256.add(hash(sig.toByteArray(),"SHA-256"));
            }
            if(a.sha1.isEmpty()){a.partial=true;a.missing="Signing certificate";}
        }catch(Exception e){a.partial=true;a.missing="Package details";}
        if(a.partial)partial++;
        engine.evaluate(a);
    }
    interface Progress {void update(int n,int total,String id);}
    void scan(Progress progress) {
        special();
        List<ApplicationInfo> installed=pm.getInstalledApplications(0);
        if(installed.size()<2)throw new IllegalStateException();
        SharedPreferences prev=ctx.getSharedPreferences("baseline",Context.MODE_PRIVATE);
        Map<String,?> old=prev.getAll();compared=!old.isEmpty();
        SharedPreferences.Editor next=prev.edit().clear();
        int n=0,seen=0,total=installed.size();
        for(ApplicationInfo ai:installed)if(ctx.getPackageName().equals(ai.packageName))total--;
        for(ApplicationInfo ai:installed){
            if(ctx.getPackageName().equals(ai.packageName))continue;
            n++;App a=new App();fill(a,ai);
            String key=a.identity(),value=a.state();
            if(old.containsKey(key)){
                seen++;
                a.changed=!a.partial&&!value.equals(old.get(key));
            }else a.fresh=compared&&!a.partial;
            if(!a.partial)next.putString(key,value);
            else if(old.get(key) instanceof String)next.putString(key,(String)old.get(key));
            apps.add(a);
            if(n==1||n%5==0||n==total)progress.update(n,total,a.id);
        }
        removed=old.size()-seen;
        if(apps.isEmpty())throw new IllegalStateException();
        if(!next.commit())gaps.add("Change history");
        apps.sort(Comparator.comparingInt((App a)->-a.priority)
          .thenComparing(a->a.hits.isEmpty()).thenComparing(a->a.system)
          .thenComparing(a->!a.fresh&&!a.changed).thenComparing(a->!a.noIcon)
          .thenComparing(a->a.name,String.CASE_INSENSITIVE_ORDER));
        done=System.currentTimeMillis();
    }
    String coverage(){
        return apps.size()+" other apps visible in this profile. "+partial+" incomplete app checks."+
            (gaps.isEmpty()?"":" Unavailable checks: "+String.join(", ",gaps)+".")+
            " Private spaces, other profiles and system exploits may be missed.";
    }
}
