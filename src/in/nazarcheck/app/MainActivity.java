package in.nazarcheck.app;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.*;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.text.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import static in.nazarcheck.app.Engine.*;

public class MainActivity extends Activity {
    static final int NAVY=0xfff2f5ff,TEAL=0xffbdf778,MINT=0xffc4fa63,BG=0xff090c14,WHITE=0xff151b29,
        LINE=0xff2a3448,SUB=0xffb0bcd2,SOFT=0xff202d28,RED=0xffff858d,AMBER=0xffffc66f,LILAC=0xffb5a8ff;
    static final String[] filters={"All","Priority","Monitoring","No icon","Special","Changes","User","System","Recent","Matches","Camera","Mic","Location","Gallery","SMS & calls","Vaults","Incomplete"};
    static final String warning="Agar koi aapka phone monitor kar raha hai, scan, report ya app hatane ka pata usse chal sakta hai. Risk ho toh kisi trusted device se help lein. Evidence sirf safe ho tab save karein.";
    static final String limits="Permissions se recording ya data transfer prove nahi hota. Installer ek app ka naam hai. Install karne wale insaan, receiving phone aur email ka pata is scan se nahi chalta.";
    LinearLayout root,body;
    int page,filter,position,offset;
    String query="",pending,selectedId;
    Audit result;
    Engine engine;
    boolean running,refresh,inCatalog;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    ListView list;
    final List<App> shown=new ArrayList<>();
    final android.util.LruCache<String,Drawable> icons=new android.util.LruCache<>(48);

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        getWindow().getDecorView().setSystemUiVisibility(0);
        root=col();root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,i)->{
            if(Build.VERSION.SDK_INT>=30){
                Insets s=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(s.left,s.top,s.right,s.bottom);
            }return i;
        });
        setContentView(root);
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,this::goBack);
        try{engine=new Engine(getAssets().open("indicators.tsv"));}catch(Exception ex){toast("Offline list unavailable. Reinstall this app.");}
        show(0);
    }
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
    @Override public void onBackPressed(){goBack();}
    void goBack(){
        if(running){moveTaskToBack(true);return;}
        if(inCatalog){inCatalog=false;show(page);}
        else if(selectedId!=null){selectedId=null;show(page);}
        else if(page!=0)show(0);else finish();
    }
    int dp(int v){return Math.round(getResources().getDisplayMetrics().density*v);}
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void pad(View v,int h,int y){v.setPadding(dp(h),dp(y),dp(h),dp(y));}
    void gap(LinearLayout p,int d){p.addView(new Space(this),dp(d),dp(d));}
    void flex(LinearLayout p,View v){p.addView(v,new LinearLayout.LayoutParams(p.getOrientation()==1?-1:0,p.getOrientation()==1?0:-2,1));}
    GradientDrawable box(int bg,int r,int border){
        GradientDrawable d=new GradientDrawable();d.setColor(bg);d.setCornerRadius(dp(r));if(border!=0)d.setStroke(dp(1),border);return d;
    }
    void press(View v,int bg,int r,int border,Runnable action){
        v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x3079b6ae),box(bg,r,border),null));
        v.setFocusable(true);v.setOnClickListener(q->action.run());
    }
    TextView tx(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);
        t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",0));t.setIncludeFontPadding(false);t.setLineSpacing(0,1.1f);
        return t;
    }
    TextView label(LinearLayout l,String s,int size,int color,boolean bold){TextView t=tx(s,size,color,bold);l.addView(t);return t;}
    void note(LinearLayout l,String s){gap(l,6);label(l,s,14,SUB,false);}
    TextView button(LinearLayout l,String name,int bg,int ink,Runnable action){
        TextView v=tx(name,15,ink,true);v.setGravity(Gravity.CENTER);pad(v,10,13);v.setMinHeight(dp(51));press(v,bg,15,0,action);l.addView(v,-1,-2);return v;
    }
    LinearLayout card(LinearLayout parent){
        gap(parent,12);LinearLayout l=col();pad(l,16,16);l.setBackground(box(WHITE,19,LINE));parent.addView(l,-1,-2);return l;
    }
    void section(String title){gap(body,22);label(body,title,19,NAVY,true);}
    void item(LinearLayout l,String title,String sub,Runnable action){
        LinearLayout p=row(),left=col();pad(p,3,12);
        label(left,title,16,NAVY,true);if(!sub.isEmpty())note(left,sub);
        flex(p,left);gap(p,8);p.addView(new Art(this,5,SUB),dp(18),dp(18));press(p,WHITE,10,0,action);l.addView(p,-1,-2);
    }
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void dialog(String title,String message){new AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("OK",null).show();}
    void confirm(String title,String message,String yes,Runnable done){
        new AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("Cancel",null).setPositiveButton(yes,(d,b)->done.run()).show();
    }
    void start(boolean back){
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(root.getWindowToken(),0);
        root.removeAllViews();list=null;
        LinearLayout bar=row();pad(bar,16,10);
        if(back){
            View arrow=new Art(this,3,NAVY);arrow.setContentDescription("Back");pad(arrow,10,10);press(arrow,WHITE,14,LINE,this::goBack);
            bar.addView(arrow,dp(42),dp(42));gap(bar,12);
        }else{
            ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.logo);bar.addView(mark,dp(36),dp(36));gap(bar,10);
        }
        flex(bar,tx(back?(inCatalog?"NazarCheck":"App details"):"NazarCheck",21,NAVY,true));
        TextView info=tx("Safety",14,TEAL,true);pad(info,12,12);press(info,SOFT,14,0,()->dialog("Safety first",warning+"\n\n"+limits));
        bar.addView(info);root.addView(bar,-1,-2);
    }
    void scroll(){
        ScrollView sc=new ScrollView(this);body=col();pad(body,16,6);sc.addView(body,-1,-2);flex(root,sc);
    }
    void nav(){
        LinearLayout nav=row();nav.setBackgroundColor(0xff101521);pad(nav,9,7);
        for(int i=0;i<3;i++){
            final int n=i;int color=i==page?TEAL:SUB;
            LinearLayout b=col();b.setGravity(Gravity.CENTER);pad(b,2,6);
            b.addView(new Art(this,i,color),dp(23),dp(23));gap(b,4);label(b,new String[]{"Scan","Apps","Protection"}[i],13,color,true).setGravity(Gravity.CENTER);
            press(b,page==i?SOFT:WHITE,16,0,()->{if(n==1&&result==null)dialog("No scan yet","Tap Scan this phone to build the app list.");else if(n==1)browse(0);else show(n);});flex(nav,b);
        }
        root.addView(nav,-1,-2);
    }
    void show(int n){
        page=n;selectedId=null;start(false);
        if(n==1&&result!=null)apps();else{scroll();if(n==2)protect();else home();gap(body,24);}
        nav();
    }
    void browse(int f){query="";position=offset=0;filter=f;show(1);}
    int count(int f){int n=0;for(App a:result.apps)if(test(a,f))n++;return n;}
    TextView tag(LinearLayout p,String text,int color){
        TextView t=label(p,text,11,color,true);t.setTypeface(Typeface.MONOSPACE);t.setLetterSpacing(.10f);return t;
    }
    void gradient(LinearLayout p){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff1f2442,0xff161e32,0xff16272c});
        g.setCornerRadius(dp(26));g.setStroke(dp(1),0xff343f59);p.setBackground(g);pad(p,17,17);
    }
    String appCount(int count){return count+(count==1?" app":" apps");}
    void home(){
        LinearLayout hero=col();gradient(hero);body.addView(hero,-1,-2);
        if(result==null){
            LinearLayout top=row();hero.addView(top,-1,-2);
            TextView chip=tag(top,"ON DEVICE",MINT);gap(top,8);flex(top,new Space(this));
            tag(top,"OFFLINE",LILAC);
            gap(hero,6);hero.addView(new Signal(this,false),-1,dp(174));
            gap(hero,6);label(hero,"Who has access?",25,NAVY,true).setGravity(Gravity.CENTER);
            gap(hero,6);label(hero,"Check for monitoring apps and hidden access.",15,SUB,false).setGravity(Gravity.CENTER);
            gap(hero,16);button(hero,"Scan this phone",MINT,BG,()->scan(null));
            gap(body,12);label(body,"A scan can be visible to someone monitoring your phone. Use a trusted device if that could put you at risk.",13,SUB,false);
            LinearLayout panel=card(body);pad(panel,14,4);
            item(panel,"Explore detection list",engine==null?"Unavailable":engine.families.size()+" families and tools  ·  Search by name",this::catalog);
            item(panel,"What this checks","App IDs, signers and access combinations",()->dialog("About this scan","The scan checks other apps visible to this profile. Known monitoring tools and unusual combinations of enabled access appear first. A photo vault, a permission request or an app without a home screen icon alone will not trigger a monitoring warning.\n\n"+limits+"\n\nComparison hashes stay on this phone. Clear them in Protection."));
        }else{
            int urgent=count(1),monitor=count(2);
            tag(hero,"SCAN REPORT    /    "+new java.text.SimpleDateFormat("hh:mm a",Locale.ENGLISH).format(new Date(result.done)),MINT);
            gap(hero,10);
            label(hero,appCount(result.apps.size())+" checked",25,NAVY,true);
            gap(hero,12);LinearLayout stats=row();hero.addView(stats,-1,-2);
            stat(stats,urgent,"Priority",RED,1);gap(stats,9);stat(stats,monitor,"Monitoring",LILAC,2);
            gap(hero,14);button(hero,"Scan again",MINT,BG,()->scan(null));
            if(result.partial>0||!result.gaps.isEmpty()){
                gap(body,10);TextView issues=label(body,"Limited checks  ·  "+result.partial+" apps, "+result.gaps.size()+" access checks   ›",14,AMBER,true);
                pad(issues,13,12);press(issues,0xff302619,14,0,()->coverage());
            }
            if(urgent+monitor==0){
                section("No monitoring flags");
                note(body,"No matching tools or high-risk combinations were found. This cannot rule out spyware.");
            }else{
                if(urgent>0)group("Check first",1,urgent,"Known spyware indicators or unusual access combinations. Verify before taking action.");
                if(monitor>0)group("Monitoring tools",2,monitor,"These apps can be used with permission. A match does not prove that someone is watching.");
            }
            section("Other findings");
            LinearLayout panel=card(body);pad(panel,14,3);
            int vault=count(15);
            if(vault>0)item(panel,"Photo vaults  ·  "+vault,"Private storage, separate from monitoring",()->browse(15));
            item(panel,"No launcher icon  ·  "+count(3),"Enabled user apps, including add-ons",()->browse(3));
            item(panel,"Special access  ·  "+count(4),"Check enabled services and keyboards",()->browse(4));
            item(panel,"Changes  ·  "+count(5),result.compared?"Since last scan  ·  "+result.removed+" no longer seen":"First comparison saved on this device",()->browse(5));
            item(panel,"All apps  ·  "+result.apps.size(),"Search names, packages and permissions",()->browse(0));
            item(panel,"Scan coverage","See limits and incomplete checks",this::coverage);
            item(panel,"Explore detection list","Search monitoring tools and spyware records",this::catalog);
            gap(body,12);button(body,"Save full report",SOFT,MINT,()->export(null));
        }
    }
    void group(String title,int category,int n,String subtitle){
        section(title);note(body,subtitle);
        int visible=0;
        for(App a:result.apps)if(test(a,category)){
            body.addView(appRow(a,true),-1,-2);if(++visible==3)break;
        }
        if(n>3){gap(body,9);button(body,"See all "+n,SOFT,MINT,()->browse(category));}
    }
    void coverage(){
        String msg=result.coverage()+"\n\nAndroid can restrict access to special settings. You can check them manually under Protection.\n\n"+limits;
        AlertDialog.Builder d=new AlertDialog.Builder(this).setTitle("Scan coverage").setMessage(msg)
            .setPositiveButton("Protection",(v,i)->show(2)).setNegativeButton("Close",null);
        if(result.partial>0)d.setNeutralButton("Affected apps",(v,i)->browse(16));
        d.show();
    }
    void stat(LinearLayout row,int n,String title,int color,int action){
        LinearLayout tile=col();pad(tile,10,12);press(tile,0xff101623,17,0xff354159,()->browse(action));
        label(tile,""+n,26,n==0?NAVY:color,true);gap(tile,3);label(tile,title+"  ›",14,n==0?SUB:color,true);flex(row,tile);
    }
    void scan(String returnId){
        if(engine==null||running)return;
        running=true;start(false);scroll();
        LinearLayout hero=col();gradient(hero);body.addView(hero,-1,-2);
        tag(hero,"SCANNING    /    OFFLINE",MINT);
        gap(hero,12);Signal signal=new Signal(this,true);hero.addView(signal,-1,dp(220));
        gap(hero,15);LinearLayout r1=row();hero.addView(r1,-1,-2);
        TextView status=tx("Reading app list",15,NAVY,true);flex(r1,status);
        TextView percent=label(r1,"…",25,MINT,true);
        gap(hero,10);TextView current=label(hero,"Reading Android packages",12,SUB,false);
        current.setTypeface(Typeface.MONOSPACE);single(current);
        section("Checking for monitoring");
        note(body,"Comparing packages and signing keys, then checking launcher visibility and special access for each app.");
        gap(body,16);tag(body,"NO DATA UPLOAD",LILAC);
        worker.execute(()->{
            try{
                Audit r=new Audit(getApplicationContext(),engine);
                r.scan((i,n,id)->runOnUiThread(()->{
                    if(isDestroyed()||!running)return;
                    int pc=(int)(100L*i/n);signal.update(pc);percent.setText(pc+"%");
                    status.setText(i+" of "+n+" apps");current.setText(id);
                }));
                runOnUiThread(()->{
                    if(isDestroyed())return;
                    result=r;running=false;icons.evictAll();
                    if(returnId!=null)for(App a:r.apps)if(a.id.equals(returnId)){details(a);return;}
                    show(0);
                });
            }catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;running=false;show(0);dialog("Scan interrupted","Android could not provide a complete app inventory. Previous results, if any, may be stale. Try again.");});}
        });
    }
    void catalog(){
        if(engine==null)return;
        inCatalog=true;start(true);
        LinearLayout header=col();pad(header,16,6);root.addView(header,-1,-2);
        label(header,"Detection list",24,NAVY,true);
        note(header,"Database entries only. Host matches require an imported log.");
        gap(header,12);
        EditText field=new EditText(this);field.setSingleLine(true);field.setHint("Search by name or package ID");field.setTextSize(15);field.setHintTextColor(SUB);field.setTextColor(NAVY);
        field.setBackground(box(WHITE,15,LINE));pad(field,14,13);header.addView(field,-1,-2);
        gap(header,10);TextView counter=tag(header,"",LILAC);
        ArrayList<Family> data=new ArrayList<>();
        ListView families=new ListView(this);families.setDivider(null);families.setPadding(dp(15),0,dp(15),dp(10));flex(root,families);
        BaseAdapter adapter=new BaseAdapter(){
            public int getCount(){return data.size();}
            public Object getItem(int i){return data.get(i);}
            public long getItemId(int i){return i;}
            public View getView(int i,View old,ViewGroup g){
                Family f=data.get(i);LinearLayout outer=col(),tile=card(outer);
                label(tile,f.name,16,NAVY,true);gap(tile,4);
                label(tile,f.type()+"  ·  "+f.counts(),13,SUB,false);
                return outer;
            }
        };
        families.setAdapter(adapter);
        families.setOnItemClickListener((v,t,i,id)->{
            Family f=data.get(i);StringBuilder b=new StringBuilder(f.type()+"\n"+f.counts()+"\n\n");
            if(result==null)b.append("Run a scan to check installed apps.");
            else if(f.packages.isEmpty()&&f.signers.isEmpty())b.append("Only imported log checks are available for this entry.");
            else{
                int matches=0;
                for(App a:result.apps)if(f.matches(a)){matches++;b.append(a.name+"\n"+a.id+"\n");}
                if(matches==0)b.append("No matching app ID or signer in the last scan. Other versions can be missed.");
                else b.append("\n"+appCount(matches)+" matched in the last scan. Verify their role in Apps.");
            }
            b.append("\n\nA match alone cannot establish a live connection or reveal a recipient.");
            dialog(f.name,b.toString());
        });
        Runnable redraw=()->{
            String q=field.getText().toString().toLowerCase(Locale.ROOT).trim();
            data.clear();
            for(Family f:engine.families.values())if(q.isEmpty()||f.name.toLowerCase(Locale.ROOT).contains(q)||f.packages.toString().toLowerCase(Locale.ROOT).contains(q))data.add(f);
            counter.setText(data.size()+" RECORDS");adapter.notifyDataSetChanged();families.setSelection(0);
        };
        field.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable e){redraw.run();}
        });redraw.run();
    }
    boolean test(App a,int f){
        switch(f){
            case 1:return a.priority==2;
            case 2:return a.priority==1;
            case 3:return a.noIcon&&!a.off&&!a.system;
            case 4:return !a.special.isEmpty();
            case 5:return a.changed||a.fresh;
            case 6:return !a.system;
            case 7:return a.system;
            case 8:return a.first>0;
            case 9:return !a.hits.isEmpty();
            case 10:return a.granted.contains("Camera");
            case 11:return a.granted.contains("Microphone");
            case 12:return a.granted.toString().contains("location");
            case 13:return a.granted.contains("Photos")||a.granted.contains("Videos")||a.granted.contains("Selected media")||a.granted.contains("Legacy storage")||a.declared.contains("All files");
            case 14:return a.granted.toString().contains("SMS")||a.granted.toString().contains("Call")||a.granted.contains("Place calls");
            case 15:return a.vault;
            case 16:return a.partial;
            default:return true;
        }
    }
    void apps(){
        EditText search=new EditText(this);search.setHint("Search apps, packages or access");search.setSingleLine(true);search.setTextSize(15);search.setText(query);search.setTextColor(NAVY);search.setHintTextColor(SUB);
        pad(search,15,13);search.setBackground(box(WHITE,16,LINE));
        LinearLayout area=col();pad(area,14,4);area.addView(search,-1,-2);gap(area,8);root.addView(area,-1,-2);
        HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips=row();scroll.addView(chips);area.addView(scroll,-1,-2);
        TextView total=tx("",13,SUB,true);pad(total,16,7);root.addView(total);
        list=new ListView(this);list.setDivider(null);list.setPadding(dp(14),0,dp(14),dp(10));list.setClipToPadding(false);
        flex(root,list);
        BaseAdapter adapter=new BaseAdapter(){
            public int getCount(){return shown.size();}
            public App getItem(int i){return shown.get(i);}
            public long getItemId(int i){return i;}
            public View getView(int i,View old,ViewGroup parent){return appRow(getItem(i),false);}
        };
        list.setAdapter(adapter);list.setOnItemClickListener((v,row,i,id)->{
            position=list.getFirstVisiblePosition();offset=list.getChildAt(0).getTop();details(shown.get(i));
        });
        Runnable redraw=()->{
            shown.clear();String q=query.trim().toLowerCase(Locale.ROOT);
            for(App a:result.apps)if(test(a,filter)&&(q.isEmpty()||(a.name+" "+a.id+" "+a.launcherName+" "+a.granted+" "+a.special+" "+a.hits+" "+a.declared).toLowerCase(Locale.ROOT).contains(q)))shown.add(a);
            if(filter==8)shown.sort((a,b)->Long.compare(b.first,a.first));
            total.setText(appCount(shown.size())+"  •  "+new String[]{"All visible","Check first","Monitoring tools","No launcher • user apps","Access observed","New or changed","User apps","System apps","Newest first","List matches","Camera granted","Microphone granted","Location granted","Media or all-files request","Calls or SMS","Photo vaults","Incomplete app checks"}[filter]);
            for(int i=0;i<filters.length;i++){
                TextView t=(TextView)chips.getChildAt(i*2);t.setTextColor(i==filter?BG:NAVY);t.setBackground(box(i==filter?TEAL:WHITE,18,i==filter?0:LINE));
            }
            adapter.notifyDataSetChanged();list.setSelectionFromTop(position,offset);
        };
        for(int i=0;i<filters.length;i++){
            int f=i;TextView t=label(chips,filters[i],14,NAVY,true);pad(t,15,11);gap(chips,7);
            t.setOnClickListener(v->{filter=f;position=offset=0;redraw.run();});
            if(i==filter)t.post(()->scroll.scrollTo(Math.max(0,t.getLeft()-dp(50)),0));
        }
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable e){query=e.toString();position=offset=0;redraw.run();}
        });
        redraw.run();
    }
    void icon(LinearLayout p,App a,int size){
        ImageView iv=new ImageView(this);
        Drawable pic=icons.get(a.id);
        if(pic==null)try{pic=getPackageManager().getApplicationIcon(a.id);icons.put(a.id,pic);}catch(Exception ignored){}
        iv.setImageDrawable(pic==null?getPackageManager().getDefaultActivityIcon():pic);p.addView(iv,dp(size),dp(size));gap(p,12);
    }
    void single(TextView t){t.setSingleLine(true);t.setEllipsize(TextUtils.TruncateAt.END);}
    View appRow(App a,boolean click){
        LinearLayout outer=col();gap(outer,8);LinearLayout panel=row();pad(panel,12,13);outer.addView(panel,-1,-2);
        if(click)press(panel,WHITE,17,LINE,()->details(a));else panel.setBackground(box(WHITE,17,LINE));
        icon(panel,a,38);LinearLayout left=col(),top=row();flex(panel,left);left.addView(top,-1,-2);
        TextView name=tx(a.name,16,NAVY,true);single(name);flex(top,name);gap(top,5);
        String status=a.priority==2?"Priority":a.priority==1?"Tool":a.vault?"Vault":a.system?"System":"User";
        label(top,status,12,a.priority==2?RED:a.priority==1?LILAC:SUB,true);
        gap(left,3);single(label(left,a.id,12,SUB,false));gap(left,5);
        TextView s=label(left,(a.fresh?"New • ":a.changed?"Changed • ":"")+(filter==16&&!click?a.missing+" unavailable":filter==8&&!click?time(a.first):a.summary()),13,a.priority==2?RED:a.priority==1?LILAC:SUB,false);
        s.setMaxLines(2);s.setEllipsize(TextUtils.TruncateAt.END);return outer;
    }
    void pair(LinearLayout p,String key,String value){
        gap(p,12);label(p,key,13,SUB,true);gap(p,3);label(p,value,15,NAVY,false).setTextIsSelectable(true);
    }
    void details(App a){
        selectedId=a.id;start(true);scroll();
        LinearLayout h=card(body),head=row();h.addView(head,-1,-2);icon(head,a,48);LinearLayout title=col();flex(head,title);
        label(title,a.name,20,NAVY,true);gap(title,4);label(title,a.id,13,SUB,false).setTextIsSelectable(true);
        gap(h,12);label(h,a.level()+"  /  "+(a.system?"System":"User app")+"  /  "+(a.off?"Disabled":"Enabled"),14,a.priority==2?RED:a.priority==1?LILAC:TEAL,true);
        if(a.partial)note(h,a.missing+" unavailable. A missing value may mean Android restricted the check.");
        if(!a.role.isEmpty()){
            gap(h,15);label(h,a.role,19,NAVY,true);note(h,a.tip);
        }
        if(a.fresh||a.changed)note(h,a.fresh?"New since previous scan":"Name, signer, app state or access changed since previous scan.");
        if(a.reasons.isEmpty()&&a.role.isEmpty())note(h,"No priority combination was found. Check whether this app belongs here.");
        for(String x:a.hits)pair(h,"Indicator match",x);
        for(String x:a.reasons)note(h,"•  "+x);
        if(a.noIcon)note(h,"No launcher icon can be normal for services, keyboards and add-ons.");
        gap(h,14);button(h,"App info  /  Force stop",MINT,BG,()->manage(a));
        gap(h,8);button(h,"Save app report",SOFT,TEAL,()->export(a));
        section("Identity and installation");
        LinearLayout id=card(body);
        pair(id,"Launcher label",a.launcher());pair(id,"Installed on this device",time(a.first));pair(id,"Last updated",time(a.last));
        pair(id,"Version",a.version.isEmpty()?"Unavailable":a.version);
        pair(id,"Installer",a.installer.equals("com.android.vending")?"Google Play  ·  "+a.installer:a.installer);
        pair(id,"Install / update requested by",a.initiator);pair(id,"Source reported by Android",a.origin);
        note(id,"Updates or restores can change these details. "+limits);
        section("Access and permissions");
        LinearLayout access=card(body);
        pair(access,"Special access observed",join(a.special));pair(access,"Granted permission flags",join(a.granted));
        pair(access,"Requested without grant",join(a.requested));pair(access,"Internet permission",a.net?"Granted":"Not observed");
        pair(access,"Declared only • verify in Settings",join(a.declared));
        note(access,"Android may restrict actual access further. Call history does not mean call recording. Check Privacy dashboard for recent use.");
        gap(access,12);button(access,"Privacy settings",SOFT,TEAL,()->settings(Settings.ACTION_PRIVACY_SETTINGS));
        section("Controls");
        LinearLayout actions=card(body);label(actions,warning,14,AMBER,false);gap(actions,12);
        button(actions,"Permissions  /  Force stop",MINT,BG,()->manage(a));
        note(actions,"App info mein Permissions ya Force stop select karein. Force stop temporary hai. Android decides which actions are available.");
        if(a.special.contains("Accessibility"))item(actions,"Accessibility settings","Review enabled services",()->settings(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        if(a.special.contains("Notification access"))item(actions,"Notification access","Review notification readers",()->settings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        if(a.special.contains("Device admin"))item(actions,"Device admin","Check Security → Device admin apps before removing.",()->settings(Settings.ACTION_SECURITY_SETTINGS));
        if(!a.system){
            gap(actions,12);button(actions,"Request uninstall",0xff391e2b,RED,()->confirm("Remove "+a.name+"?",a.id+"\n\n"+warning+"\n\nAndroid will ask you to confirm. Uninstalling can erase app data.","Continue",()->open(new Intent(Intent.ACTION_DELETE,Uri.parse("package:"+a.id)),true)));
        }else note(actions,"System app. Avoid disabling core Android components.");
        section("Signing certificate");
        LinearLayout signatures=card(body);
        pair(signatures,"Current SHA-256",join(a.sha256));pair(signatures,"Current SHA-1",join(a.sha1));
        note(signatures,"A signing key can be shared across apps. It cannot identify the person who installed an app.");
        gap(body,28);
    }
    void manage(App a){open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+a.id)),true);}
    void settings(String action){open(new Intent(action),false);}
    void open(Intent intent,boolean rescan){
        try{refresh=rescan;startActivity(intent);}
        catch(Exception ex){refresh=false;try{startActivity(new Intent(Settings.ACTION_SETTINGS));toast("Look up this option in Settings.");}catch(Exception ignored){toast("Unavailable on this phone.");}}
    }
    @Override protected void onResume(){
        super.onResume();
        if(refresh){refresh=false;scan(selectedId);}
    }
    void protect(){
        LinearLayout library=card(body);pad(library,14,4);
        item(library,"Detection list","Find a tool such as Pinardin or Mrecorder",this::catalog);
        section("Device checks");
        LinearLayout device=card(body);
        label(device,"Android "+Build.VERSION.RELEASE+"  ·  "+Build.MANUFACTURER+" "+Build.MODEL,17,NAVY,true);
        pair(device,"Security patch date",Build.VERSION.SECURITY_PATCH);
        pair(device,"Screen lock",getSystemService(KeyguardManager.class).isDeviceSecure()?"PIN, password or pattern set":"No secure screen lock reported");
        note(device,"Check for updates manually. This date alone cannot confirm that every vulnerability is fixed.");
        item(device,"System updates","Check for Android and vendor security fixes",()->settings("android.settings.SYSTEM_UPDATE_SETTINGS"));
        item(device,"Privacy dashboard","Recent camera, mic and location use, where supported",()->settings(Settings.ACTION_PRIVACY_SETTINGS));
        item(device,"Security settings","Device admin apps and security options",()->settings(Settings.ACTION_SECURITY_SETTINGS));
        section("Check a log or bug report");
        LinearLayout log=card(body);
        label(log,"Offline file check",16,NAVY,true);
        note(log,"Choose your own DNS log, CSV, text file or Android bug report ZIP. Checks exact package names and hosts, up to 64 MiB uncompressed. No live traffic capture.");
        note(log,"Reports contain private data. Choose a local file and keep it private. Only matching strings are shown.");
        gap(log,12);button(log,"Choose local file",MINT,BG,()->{
            Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_LOCAL_ONLY,true);
            try{startActivityForResult(pick,20);}catch(Exception e){toast("File picker unavailable.");}
        });
        section("Special permissions");
        LinearLayout links=card(body);pad(links,13,4);
        item(links,"Accessibility","Check services that can read or control the screen",()->settings(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        item(links,"Notification access","Review apps that can read notifications",()->settings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        item(links,"VPN","Check unfamiliar network profiles",()->settings(Settings.ACTION_VPN_SETTINGS));
        item(links,"Keyboards","Check all enabled input methods",()->settings(Settings.ACTION_INPUT_METHOD_SETTINGS));
        item(links,"Usage access","Review access to app activity",()->settings(Settings.ACTION_USAGE_ACCESS_SETTINGS));
        item(links,"Display over other apps","Check overlay access",()->settings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
        item(links,"Install unknown apps","Review apps allowed to install APKs",()->settings(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES));
        if(Build.VERSION.SDK_INT>=30)item(links,"All files access","Review broad storage access",()->settings(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
        section("Beyond the scan");
        LinearLayout tips=card(body);
        label(tips,"Check linked accounts too",16,NAVY,true);
        note(tips,"From a trusted device, check Google Account → Security → Your devices and WhatsApp → Linked devices. Check Google Maps location sharing. Account access can expose data without a new app.");
        gap(tips,14);label(tips,"Run a second check",16,NAVY,true);
        note(tips,"In Google Play, tap your profile → Play Protect → Scan. For serious targeted surveillance, get specialist help from another device before changing this phone.");
        gap(tips,14);label(tips,"What this app can miss",16,NAVY,true);
        note(tips,"Other profiles, private spaces, disguised or new software, system exploits and account misuse. No finding is a guarantee. The priority list checks unusual access combinations on user apps. Single privileges stay in Special access. Check System and No icon separately.");
        section("Offline database");
        LinearLayout about=card(body);
        if(engine!=null)label(about,engine.keys+" packages  ·  "+engine.certs+" signers\n"+engine.domains+" hosts / IPs",16,TEAL,true);
        note(about,"Snapshot 16 Dec 2026. New indicators require an app update. Historical domains can change owners. Package IDs can be reused.");
        item(about,"Sources and licences","Public indicators adapted for local matching",()->dialog("Data credits",credits()));
        item(about,"Clear comparison history","Removes the local baseline and current results",()->confirm("Clear scan history?","Exported reports will remain where you saved them.","Clear",()->{
            getSharedPreferences("baseline",MODE_PRIVATE).edit().clear().apply();result=null;shown.clear();icons.evictAll();show(0);
        }));
        note(about,"NazarCheck 2.0  •  No internet permission. Scan history stores hashes of app identifiers and selected state in private storage. No advertising or analytics.");
    }
    String credits(){
        return "Échap • stalkerware-indicators (ioc.yaml and watchware.yaml), CC BY 4.0\nhttps://github.com/AssoEchap/stalkerware-indicators\nhttps://creativecommons.org/licenses/by/4.0/\n\nAmnesty International Security Lab • Pegasus, 2023 Android campaign, Wintego Helios, NoviSpy. CC BY 2.0\nhttps://github.com/AmnestyTech/investigations\nhttps://creativecommons.org/licenses/by/2.0/\n\nSelected public packages, signing fingerprints and hosts were extracted, normalised and deduplicated. Pinardin package IDs from Google Play and AppBrain. Remote support, AirDroid Parental Control and vault package IDs from Google Play. No endorsement implied.";
    }
    void export(App app){
        confirm("Save sensitive information?","This report lists "+(app==null?"all scanned apps":"this app")+", access and install details. Use a safe local folder. Cloud folders may sync to other devices.","Choose folder",()->{
            StringBuilder sb=new StringBuilder("NazarCheck 2.0    "+time(result.done)+"\nAndroid "+Build.VERSION.RELEASE+"    Security patch "+Build.VERSION.SECURITY_PATCH+"\n"+result.coverage()+"\n"+limits+"\nSignals are for review only. No result proves a device is clean or compromised.\n\n");
            if(app!=null)sb.append(app.details());else for(App a:result.apps)sb.append(a.details()).append("\n");
            pending=sb.append("\n").append(credits()).toString();
            Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain").putExtra(Intent.EXTRA_LOCAL_ONLY,true).putExtra(Intent.EXTRA_TITLE,"App-review-"+result.done+".txt");
            try{startActivityForResult(i,10);}catch(Exception ex){pending=null;toast("File picker unavailable.");}
        });
    }
    @Override protected void onActivityResult(int request,int code,Intent data){
        super.onActivityResult(request,code,data);
        final String report=pending;pending=null;
        if(code!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        if(!"content".equals(uri.getScheme())){toast("Choose a local document.");return;}
        if(request==10){
            if(report==null){toast("Please export again.");return;}
            worker.execute(()->{
                try(OutputStream f=getContentResolver().openOutputStream(uri,"wt")){f.write(report.getBytes(StandardCharsets.UTF_8));}
                catch(Exception e){runOnUiThread(()->toast("Could not save. Try another folder."));return;}
                runOnUiThread(()->toast("Report saved."));
            });
        }else if(request==20&&engine!=null){
            AlertDialog progress=new AlertDialog.Builder(this).setTitle("Checking file locally…").setMessage("Reading only the selected document.").setCancelable(false).show();
            worker.execute(()->{
                String msg;
                try(InputStream in=getContentResolver().openInputStream(uri)){msg=new LogCheck(engine).read(in);}
                catch(Exception ex){msg="Cannot check this file. Choose a plain text log with host names or a standard Android bug report ZIP.";}
                final String m=msg;
                runOnUiThread(()->{if(!isDestroyed()){progress.dismiss();dialog("Offline file result",m);}});
            });
        }
    }
}
