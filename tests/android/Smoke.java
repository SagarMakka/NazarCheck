package in.nazarcheck.app;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.concurrent.atomic.AtomicBoolean;
public class Smoke extends Instrumentation{
 public void onCreate(Bundle args){super.onCreate(args);start();}
 void report(String s){Bundle b=new Bundle();b.putString("result",s);sendStatus(1,b);}
 public void onStart(){
  Bundle b=new Bundle();
  try{
   MainActivity a=(MainActivity)startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   report("Launched");
   runOnMainSync(()->a.scan(null));
   AtomicBoolean busy=new AtomicBoolean(true);
   for(int i=0;i<400&&busy.get();i++){Thread.sleep(400);runOnMainSync(()->busy.set(a.running));}
   if(busy.get()||a.result==null)throw new AssertionError("No scan");
   report("Scanned "+a.result.coverage());
   Engine.App qa=null;
   for(Engine.App app:a.result.apps)if("in.nazarcheck.smoke".equals(app.id))qa=app;
   if(qa==null||!qa.noIcon||qa.first<=0||qa.sha256.isEmpty()||qa.priority!=0)throw new AssertionError("No-icon check");
   report("No-icon test package read with installer "+qa.installer+" and signer");
   final Engine.App sample=qa;
   runOnMainSync(()->a.browse(3));waitForIdleSync();
   if(a.shown.isEmpty())throw new AssertionError("No filter results");
   runOnMainSync(()->a.details(sample));waitForIdleSync();
   report("Details opened");
   runOnMainSync(()->a.goBack());waitForIdleSync();
   runOnMainSync(()->a.show(2));waitForIdleSync();
   report("Protection opened");
   runOnMainSync(()->a.show(0));waitForIdleSync();
   runOnMainSync(()->a.catalog());waitForIdleSync();
   if(!a.inCatalog||a.engine.families.get("Mrecorder").packages.size()!=4)throw new AssertionError("Catalogue");
   runOnMainSync(()->a.goBack());waitForIdleSync();
   report("Catalogue opened and back returned");
   // Only in this instrumentation process. These simulated results are never installed or persisted.
   Engine.App parent=new Engine.App(),ordinary=new Engine.App(),vault=new Engine.App(),record=new Engine.App();
   parent.id="com.pinaidea.pinaguardian.parent";parent.name="QA parent";
   ordinary.id="com.openai.chatgpt";ordinary.name="QA permissions";ordinary.net=true;
   java.util.Collections.addAll(ordinary.granted,"Microphone","Camera","Photos","Contacts","Location");
   vault.id="com.hideitpro";vault.name="QA vault";
   record.id="test.fingerprint";record.name="QA known key";record.sha1.add(a.engine.families.get("Mrecorder").signers.iterator().next());
   runOnMainSync(()->{
     for(Engine.App row:new Engine.App[]{ordinary,vault,parent,record}){a.engine.evaluate(row);a.result.apps.add(0,row);}
     a.show(0);
   });waitForIdleSync();
   runOnMainSync(()->a.browse(1));
   if(!a.shown.contains(record)||a.shown.contains(parent)||a.shown.contains(ordinary)||a.shown.contains(vault))throw new AssertionError("Priority");
   runOnMainSync(()->a.browse(2));
   if(!a.shown.contains(parent)||a.shown.contains(record)||a.shown.contains(ordinary)||a.shown.contains(vault))throw new AssertionError("Monitoring");
   runOnMainSync(()->a.browse(15));
   if(!a.shown.contains(vault)||a.shown.contains(record)||a.shown.contains(ordinary)||a.shown.contains(parent))throw new AssertionError("Vaults");
   runOnMainSync(()->{
      a.result.apps.removeAll(java.util.Arrays.asList(ordinary,vault,parent,record));
      a.show(0);
   });waitForIdleSync();
   report("Synthetic grouping verified for Priority, Monitoring, Vaults and ordinary permissions");
   b.putString("outcome","PASS");finish(Activity.RESULT_OK,b);
  }catch(Throwable t){b.putString("outcome","FAIL "+android.util.Log.getStackTraceString(t));finish(Activity.RESULT_CANCELED,b);}
 }
}
