package com.quickfill.assistant;
import android.app.*;
import android.os.Bundle;
import android.graphics.Color;
import android.net.Uri;
import android.text.InputType;
import android.view.*;
import android.webkit.*;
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
 private Vault vault; private LinearLayout root,cards; private WebView web; private TextView address;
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
 private void showProfiles(){if(web!=null){web.destroy();web=null;}browser=false;ready=false;layout();root.addView(text("QuickFill 0.11",30));root.addView(text("Unofficial booking assistant • saved details stay on this device",14));ScrollView scroll=new ScrollView(this);LinearLayout content=column();scroll.addView(content);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));generalInputs.clear();content.addView(text("General Details (for Seva bookings)",20));content.addView(text("Optional when saving for Darshan; required on the shown Seva form.",13));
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
 private void showBrowser(){browser=true;ready=false;layout();LinearLayout tools=new LinearLayout(this);tools.addView(button("Profiles",()->showProfiles()));tools.addView(button("Back",()->{if(web.canGoBack())web.goBack();}));tools.addView(button("Reload",()->web.reload()));root.addView(tools);address=text("QuickFill 0.11 • "+HOME,12);root.addView(address);web=new WebView(this);WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setJavaScriptCanOpenWindowsAutomatically(false);s.setSupportMultipleWindows(false);CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){if(!r.isForMainFrame())return false;if(official(r.getUrl().toString()))return false;message("External page blocked. Use the official website in Chrome if needed.");return true;}@Override public void onPageStarted(WebView v,String url,android.graphics.Bitmap f){ready=false;address.setText("QuickFill 0.11 • "+url);if(!official(url))v.stopLoading();}@Override public void onPageFinished(WebView v,String url){ready=official(url)&&url.equals(v.getUrl());address.setText("QuickFill 0.11 • "+url);}});root.addView(web,new LinearLayout.LayoutParams(-1,0,1));Button fill=button("AUTO FILL TEXT / ID",()->fill());fill.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ACCENT));fill.setTextColor(Color.WHITE);root.addView(fill);
 LinearLayout guide=column();guide.setPadding(dp(8),dp(4),dp(8),dp(4));
 TextView choiceHint=text("",14);LinearLayout controls=new LinearLayout(this);
 final int[] person={0};
 Runnable update=()->{JSONObject p=saved.optJSONObject(person[0]);if(p==null){choiceHint.setText("No saved profile");return;}choiceHint.setText("Person "+(person[0]+1)+" of "+saved.length()+" • Gender: "+p.optString("gender","Not saved")+" • ID proof: "+(p.optString("idType").isEmpty()?"Not saved":p.optString("idType")));};
 controls.addView(button("Previous person",()->{if(person[0]>0){person[0]--;update.run();}}),new LinearLayout.LayoutParams(0,-2,1));
 controls.addView(button("Next person",()->{if(person[0]+1<saved.length()){person[0]++;update.run();}}),new LinearLayout.LayoutParams(0,-2,1));
 guide.addView(choiceHint);guide.addView(controls);guide.addView(text("Tap the website dropdowns yourself, select the saved choices above, then tap AUTO FILL TEXT / ID again.",12));update.run();guide.setVisibility(View.GONE);
 Button toggle=button("Show saved dropdown choices",()->{guide.setVisibility(guide.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE);});
 root.addView(toggle);root.addView(guide);
 Button check=button("Check dropdown",()->checkDropdown());check.setFocusable(false);root.addView(check);web.loadUrl(HOME);}
 private void fill(){if(checking){message("Finish the dropdown check first");return;}if(!ready||web==null||!official(web.getUrl())){message("Wait for the official pilgrim form to load");return;}CheckBox replaceGeneral=new CheckBox(this);replaceGeneral.setText("Replace existing Seva General Details with saved values this time");new AlertDialog.Builder(this).setView(replaceGeneral).setTitle("Fill pilgrim details?").setMessage("Use "+saved.length()+" saved profile(s) in order. Select Gender and Photo ID Proof yourself on the website. This action fills supported editable fields only. General Details will be used only for supported Seva forms. Existing entries are preserved unless you select the General Details option below.").setNegativeButton("Cancel",null).setPositiveButton("Fill",(d,w)->{if(!ready||web==null||!official(web.getUrl()))return;try(InputStream in=getAssets().open("fill.js");ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);String script=new String(out.toByteArray(),StandardCharsets.UTF_8);String payload=JSONObject.quote(new JSONObject().put("profiles",saved).put("general",general).put("replaceGeneral",replaceGeneral.isChecked()).put("manualDropdowns",true).toString()).replace("\u2028","\\u2028").replace("\u2029","\\u2029");WebView target=web;
 String token="qf"+UUID.randomUUID().toString().replace("-","");
 String property=JSONObject.quote(token);
 String start="window["+property+"]=null;("+script+")(JSON.parse("+payload+")).then(r=>window["+property+"]=r).catch(()=>window["+property+"]={error:'Form changed. Review the visible fields.'});void 0";
 if(fillBusy){message("Auto Fill is already running");return;}
 fillBusy=true;
 target.evaluateJavascript(start,ignored->readFillResult(target,token,0));}catch(Exception e){fillBusy=false;message("Could not run autofill");}}).show();}
 private boolean checking=false;
 private void checkDropdown(){
 if(!ready||web==null||!official(web.getUrl())){message("Open the official booking details first");return;}
 if(fillBusy||checking){message("A check or fill is already running");return;}
 final WebView target=web;final String url=target.getUrl();
 try(InputStream in=getAssets().open("dropdown-check.js");ByteArrayOutputStream out=new ByteArrayOutputStream()){
 byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
 String script=new String(out.toByteArray(),StandardCharsets.UTF_8);
 checking=true;message("Now tap Gender or Photo ID Proof on the website and leave the menu open.");
 target.postDelayed(()->sampleDropdown(target,url,script,0,null),1000);
 }catch(Exception e){checking=false;message("Could not start dropdown check");}
 }
 private void sampleDropdown(WebView target,String url,String script,int attempt,JSONObject last){
 if(target!=web||!ready||!official(target.getUrl())||!url.equals(target.getUrl())||isDestroyed()){checking=false;return;}
 target.evaluateJavascript(script,result->{
 if(target!=web||!ready||!url.equals(target.getUrl())||isDestroyed()){checking=false;return;}
 JSONObject sample=last;
 try{sample=new JSONObject(result);}catch(Exception ignored){}
 if(sample!=null&&(sample.optInt("options")>0||sample.optInt("roleMenus")>0||sample.has("error"))){checking=false;showDropdownCheck(sample);return;}
 if(attempt>=24){checking=false;if(sample!=null)showDropdownCheck(sample);else message("No diagnostic result. Select manually.");return;}
 final JSONObject next=sample;target.postDelayed(()->sampleDropdown(target,url,script,attempt+1,next),350);
 });
 }
 private void showDropdownCheck(JSONObject sample){
 StringBuilder s=new StringBuilder();
 if(sample.has("error"))s.append(sample.optString("error"));
 else{
 s.append("Visible menus: ").append(sample.optInt("menus")).append("\nVisible options: ").append(sample.optInt("options")).append("\nRole menus: ").append(sample.optInt("roleMenus"));
 JSONArray fields=sample.optJSONArray("fields");if(fields!=null)for(int i=0;i<fields.length();i++){JSONObject f=fields.optJSONObject(i);if(f!=null)s.append("\n").append(f.optString("field")).append(" #").append(f.optInt("index")).append(": ").append(f.optInt("local")).append(" local options").append(f.optBoolean("disabled")?" (disabled)":"");}
 s.append("\n\nNo personal values were read. Select the dropdown manually and use AUTO FILL again for ID numbers.");
 }
 new AlertDialog.Builder(this).setTitle("QuickFill 0.11 dropdown check").setMessage(s.toString()).setPositiveButton("OK",null).show();
 }
 private boolean fillBusy=false;
 private void readFillResult(WebView target,String token,int attempt){
 if(target!=web||!ready||!official(target.getUrl())||isDestroyed()){fillBusy=false;return;}
 String key=JSONObject.quote(token);
 target.evaluateJavascript("(function(){const r=window["+key+"];if(r)delete window["+key+"];return r||null})()",result->{
 if(target!=web||isDestroyed()){fillBusy=false;return;}
 if("null".equals(result)&&attempt<600){target.postDelayed(()->readFillResult(target,token,attempt+1),100);return;}
 fillBusy=false;
 try{JSONObject r=new JSONObject(result);new AlertDialog.Builder(this).setTitle(r.has("error")?"Unable to fill":"Autofill result").setMessage(r.has("error")?r.getString("error"):r.optString("form","Booking")+": "+r.optInt("filled")+" updated, "+r.optInt("already")+" already matched.\n\n"+r.optString("notice")).setPositiveButton("OK",null).show();}
 catch(Exception e){message("Review the form. No confirmed fill result.");}
 });
 }
 @Override public void onBackPressed(){if(browser&&web!=null&&web.canGoBack())web.goBack();else if(browser)showProfiles();else super.onBackPressed();}
 @Override protected void onDestroy(){if(web!=null)web.destroy();super.onDestroy();}
}
