package com.quickfill.assistant;
import android.app.*;
import android.os.Bundle;
import android.graphics.Color;
import android.net.Uri;
import android.text.InputType;
import android.view.*;
import org.mozilla.geckoview.*;
import org.mozilla.geckoview.GeckoSession.NavigationDelegate.LoadRequest;
import org.mozilla.geckoview.AllowOrDeny;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public class MainActivity extends Activity {
 private static final String HOME="https://ttdevasthanams.ap.gov.in/";
 private static final int INK=Color.rgb(57,39,28), ACCENT=Color.rgb(146,77,26);
 private final ArrayList<Profile> rows=new ArrayList<>();
 private JSONArray saved=new JSONArray();
 private JSONObject general=new JSONObject();
 private final LinkedHashMap<String,EditText> generalInputs=new LinkedHashMap<>();
 private Vault vault; private LinearLayout root,cards; private GeckoView web; private GeckoSession session; private static GeckoRuntime runtime; private WebExtension.Port port; private String currentUrl=HOME; private boolean canGoBack=false,fillBusy=false; private String requestId=null; private Button fillButton; private TextView address;
 private boolean browser=false,ready=false,loadFailed=false;
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE,WindowManager.LayoutParams.FLAG_SECURE);vault=new Vault(this);try{String raw=vault.load(); if(raw.trim().startsWith("[")){saved=new JSONArray(raw);}else{JSONObject data=new JSONObject(raw);saved=data.getJSONArray("profiles");general=data.getJSONObject("general");}}catch(Exception e){message("Saved data could not be opened. Clear it before saving again.");loadFailed=true;}showProfiles();}
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private void message(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 private void layout(){root=column();root.setBackgroundColor(Color.rgb(255,249,242));root.setPadding(dp(16),dp(12),dp(16),dp(12));root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(dp(16)+insets.getSystemWindowInsetLeft(),dp(12)+insets.getSystemWindowInsetTop(),dp(16)+insets.getSystemWindowInsetRight(),dp(12)+insets.getSystemWindowInsetBottom());return insets;});setContentView(root);root.requestApplyInsets();}
 private TextView text(String value,int size){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(INK);t.setPadding(0,dp(5),0,dp(5));return t;}
 private Button button(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setOnClickListener(v->action.run());return b;}
 private EditText field(LinearLayout parent,String label,String value,int type){parent.addView(text(label,14));EditText e=new EditText(this);e.setTextSize(16);e.setInputType(type|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);e.setSingleLine(true);e.setText(value);e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);parent.addView(e,new LinearLayout.LayoutParams(-1,-2));return e;}
 private Spinner spinner(LinearLayout parent,String label,String[] values,String current){parent.addView(text(label,14));Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values);s.setAdapter(a);for(int i=0;i<values.length;i++)if(values[i].equals(current))s.setSelection(i);parent.addView(s,new LinearLayout.LayoutParams(-1,dp(48)));return s;}
 private String normalizeProof(String value){return "Aadhaar".equalsIgnoreCase(value)||"Aadhar".equalsIgnoreCase(value)||"Aadhar Card".equalsIgnoreCase(value)?"Aadhaar Card":value;}
 private class Profile {
 EditText name,age,id; Spinner gender,idType; LinearLayout card;
 Profile(JSONObject data){card=column();card.setPadding(dp(12),dp(8),dp(12),dp(12));card.setBackgroundColor(Color.WHITE);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);cards.addView(card,p);card.addView(text("Pilgrim",20));name=field(card,"Name",data.optString("name"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);age=field(card,"Age",data.optString("age"),InputType.TYPE_CLASS_NUMBER);gender=spinner(card,"Gender",new String[]{"Select","Male","Female","Transgender"},data.optString("gender"));idType=spinner(card,"Photo ID Proof (optional)",new String[]{"Select","Aadhaar Card","Passport"},normalizeProof(data.optString("idType")));id=field(card,"Photo ID number (optional; enter on website if preferred)",data.optString("idNumber"),InputType.TYPE_CLASS_TEXT);card.addView(button("Remove pilgrim",()->{rows.remove(this);cards.removeView(card);}));}
 JSONObject json()throws Exception{String n=name.getText().toString().trim(),a=age.getText().toString().trim();String g=gender.getSelectedItem().toString(),t=idType.getSelectedItem().toString(),i=id.getText().toString().trim();if(n.isEmpty()||a.isEmpty()||Integer.parseInt(a)<0||Integer.parseInt(a)>120||g.equals("Select"))throw new IllegalArgumentException();if(!i.isEmpty()&&t.equals("Select"))throw new IllegalArgumentException();return new JSONObject().put("name",n).put("age",a).put("gender",g).put("idType",t.equals("Select")?"":t).put("idNumber",i);}
 }
 private void add(JSONObject o){rows.add(new Profile(o));}
 private void showProfiles(){closeBrowser();browser=false;ready=false;layout();root.addView(text("QuickFill Firefox 0.12",30));root.addView(text("Unofficial booking assistant • saved details stay on this device",14));ScrollView scroll=new ScrollView(this);LinearLayout content=column();scroll.addView(content);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));generalInputs.clear();content.addView(text("General Details (for Seva bookings)",20));content.addView(text("Optional when saving for Darshan; required on the shown Seva form.",13));
 generalInputs.put("gothram",field(content,"Gothram",general.optString("gothram"),InputType.TYPE_CLASS_TEXT));
 generalInputs.put("email",field(content,"Email Address",general.optString("email"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS));
 generalInputs.put("city",field(content,"City",general.optString("city"),InputType.TYPE_CLASS_TEXT));
 generalInputs.put("state",field(content,"State",general.optString("state"),InputType.TYPE_CLASS_TEXT));
 generalInputs.put("country",field(content,"Country",general.optString("country"),InputType.TYPE_CLASS_TEXT));
 generalInputs.put("pincode",field(content,"Pincode",general.optString("pincode"),InputType.TYPE_CLASS_NUMBER));
 generalInputs.get("pincode").setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
 content.addView(text("Pilgrim / Gruhastha Details",20));content.addView(text("Save profiles in booking form order. For Seva, you can complete the remaining people manually.",13));cards=column();content.addView(cards);rows.clear();for(int i=0;i<saved.length();i++){JSONObject p=saved.optJSONObject(i);if(p!=null)add(p);}if(rows.isEmpty())add(new JSONObject());content.addView(button("+ Add another pilgrim",()->add(new JSONObject())));root.addView(button("Save details",()->save()));root.addView(button("Open TTD website",()->{if(save())showBrowser();}));root.addView(button("Delete saved details",()->new AlertDialog.Builder(this).setTitle("Delete all saved profiles?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{try{vault.clear();saved=new JSONArray();general=new JSONObject();loadFailed=false;showProfiles();}catch(Exception e){message("Could not delete saved data");}}).show()));}
 private boolean save(){if(loadFailed){message("Delete inaccessible saved data before saving again.");return false;}try{JSONArray a=new JSONArray();for(Profile r:rows)a.put(r.json());if(a.length()==0){message("Add at least one pilgrim");return false;}JSONObject g=new JSONObject();for(Map.Entry<String,EditText> e:generalInputs.entrySet())g.put(e.getKey(),e.getValue().getText().toString().trim());vault.save(new JSONObject().put("profiles",a).put("general",g).toString());saved=a;general=g;message("Details saved on this device");return true;}catch(IllegalArgumentException e){message("Check name, age, gender and ID type for every pilgrim");return false;}catch(Exception e){message("Could not save details securely");return false;}}
 private boolean official(String url){try{Uri u=Uri.parse(url);return "https".equals(u.getScheme())&&(u.getPort()==-1||u.getPort()==443)&&u.getUserInfo()==null&&("ttdevasthanams.ap.gov.in".equals(u.getHost())||"tirupatibalaji.ap.gov.in".equals(u.getHost()));}catch(Exception e){return false;}}
 private void closeBrowser(){
  ready=false;fillBusy=false;requestId=null;canGoBack=false;
  if(port!=null){WebExtension.Port old=port;port=null;old.disconnect();}
  if(web!=null){web.releaseSession();web=null;}
  if(session!=null){session.close();session=null;}
 }
 private void showBrowser(){
  closeBrowser();browser=true;layout();
  LinearLayout tools=new LinearLayout(this);
  tools.addView(button("Profiles",()->showProfiles()),new LinearLayout.LayoutParams(0,-2,1));
  tools.addView(button("Back",()->{if(session!=null&&canGoBack)session.goBack();}),new LinearLayout.LayoutParams(0,-2,1));
  tools.addView(button("Reload",()->{if(session!=null)session.reload();}),new LinearLayout.LayoutParams(0,-2,1));
  root.addView(tools);address=text("Firefox engine • Loading",12);root.addView(address);
  web=new GeckoView(this);root.addView(web,new LinearLayout.LayoutParams(-1,0,1));
  fillButton=button("AUTO FILL",()->fill());fillButton.setEnabled(false);
  fillButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ACCENT));fillButton.setTextColor(Color.WHITE);root.addView(fillButton);
  root.addView(button("Saved dropdown choices",()->showChoices()));
  root.addView(text("Firefox Edition • Fill only where the portal permits. Review and submit manually.",12));
  try{
   if(runtime==null)runtime=GeckoRuntime.create(getApplicationContext());
   GeckoSession s=new GeckoSession();session=s;currentUrl=HOME;
   s.setContentDelegate(new GeckoSession.ContentDelegate(){});
   s.setNavigationDelegate(new GeckoSession.NavigationDelegate(){
    @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession source,LoadRequest req){
     if(official(req.uri)&&req.target!=GeckoSession.NavigationDelegate.TARGET_WINDOW_NEW)return GeckoResult.fromValue(AllowOrDeny.ALLOW);
     message("External or new-window navigation blocked. Use the official browser directly if required.");
     return GeckoResult.fromValue(AllowOrDeny.DENY);
    }
    @Override public void onLocationChange(GeckoSession source,String url,List<GeckoSession.PermissionDelegate.ContentPermission> perms,Boolean gesture){
     if(source!=session)return;currentUrl=url;address.setText("Firefox 0.12 • "+(official(url)?Uri.parse(url).getHost():"Page unavailable"));
    }
    @Override public void onCanGoBack(GeckoSession source,boolean value){if(source==session)canGoBack=value;}
   });
   s.open(runtime);web.setSession(s);
   runtime.getWebExtensionController().ensureBuiltIn("resource://android/assets/quickfill/","quickfill-firefox@example.invalid").accept(ext->{
    if(session!=s||isDestroyed())return;
    s.getWebExtensionController().setMessageDelegate(ext,new WebExtension.MessageDelegate(){
     @Override public void onConnect(WebExtension.Port candidate){
      if(session!=s||candidate.sender.session!=s||!candidate.sender.isTopLevel()||!official(candidate.sender.url)){candidate.disconnect();return;}
      if(port!=null&&port!=candidate)port.disconnect();
      port=candidate;ready=true;fillButton.setEnabled(true);
      candidate.setDelegate(new WebExtension.PortDelegate(){
       @Override public void onPortMessage(Object message,WebExtension.Port sender){
        if(sender!=port||session!=s||!official(currentUrl)||!(message instanceof JSONObject))return;
        JSONObject result=(JSONObject)message;
        if(requestId==null||!requestId.equals(result.optString("id")))return;
        fillBusy=false;requestId=null;fillButton.setEnabled(true);
        JSONObject r=result.optJSONObject("result");
        if(r==null){message("No confirmed fill result. Review the form.");return;}
        new AlertDialog.Builder(MainActivity.this).setTitle(r.has("error")?"Unable to fill":"Autofill result").setMessage(r.has("error")?r.optString("error"):r.optString("form","Booking")+": "+r.optInt("filled")+" updated, "+r.optInt("already")+" already matched.\n\n"+r.optString("notice")).setPositiveButton("OK",null).show();
       }
       @Override public void onDisconnect(WebExtension.Port sender){
        if(sender==port){port=null;ready=false;fillBusy=false;requestId=null;if(fillButton!=null)fillButton.setEnabled(false);}
       }
      });
     }
    },"quickfill");
    s.loadUri(HOME);
   },error->{if(session==s){message("Firefox extension could not start. Manual browsing is available.");s.loadUri(HOME);}});
  }catch(Exception e){message("Firefox engine could not start on this device.");}
 }
 private void showChoices(){
  StringBuilder b=new StringBuilder();
  for(int i=0;i<saved.length();i++){JSONObject p=saved.optJSONObject(i);if(p!=null)b.append("Person ").append(i+1).append(": ").append(p.optString("gender")).append(" / ").append(p.optString("idType")).append("\n");}
  new AlertDialog.Builder(this).setTitle("Saved choices").setMessage(b.toString()).setPositiveButton("OK",null).show();
 }
 private void fill(){
  if(!ready||port==null||fillBusy||!official(currentUrl)){message("Open the official booking form and wait for the extension.");return;}
  final WebExtension.Port target=port;
  CheckBox allowMenus=new CheckBox(this);allowMenus.setText("Try normal dropdown selection only if permitted by this booking service");
  new AlertDialog.Builder(this).setTitle("Fill saved details?").setMessage("Use "+saved.length()+" saved profile(s) in order. Only supported fields will be filled. If a menu refuses a programmatic selection, choose it yourself. OTP, CAPTCHA and booking submission remain manual.").setView(allowMenus).setNegativeButton("Cancel",null).setPositiveButton("Fill",(d,w)->{
   if(port!=target||!ready||fillBusy||!official(currentUrl))return;
   try{
    final String id=UUID.randomUUID().toString();requestId=id;fillBusy=true;fillButton.setEnabled(false);
    JSONObject data=new JSONObject().put("profiles",saved).put("general",general).put("replaceGeneral",false).put("manualDropdowns",!allowMenus.isChecked());
    target.postMessage(new JSONObject().put("type","fill").put("id",id).put("data",data));
    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->{
     if(id.equals(requestId)){requestId=null;fillBusy=false;if(fillButton!=null)fillButton.setEnabled(ready);message("No confirmed fill result. Review fields manually.");}
    },60000);
   }catch(Exception e){requestId=null;fillBusy=false;fillButton.setEnabled(ready);message("Could not fill.");}
  }).show();
 }
 @Override public void onBackPressed(){if(browser&&session!=null&&canGoBack)session.goBack();else if(browser)showProfiles();else super.onBackPressed();}
 @Override protected void onDestroy(){closeBrowser();super.onDestroy();}
}
