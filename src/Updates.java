package app.stratalens.offline;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.*;
import android.os.Build;
import android.widget.TextView;
import java.net.URL;
import java.io.*;
import java.util.*;
import java.security.MessageDigest;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

final class Updates {
 static final String BASE="https://github.com/Bin2hellnbak/StrataLens/releases/";
 final Main a;
 final SharedPreferences prefs;
 volatile HttpsURLConnection connection;
 volatile int generation;
 Thread thread;
 AlertDialog dialog;
 boolean visible,fromSettings;
 JSONObject available;
 Updates(Main main){a=main;prefs=a.getSharedPreferences("updates",0);}
 void start(){
  visible=true;
  if(fromSettings){
   fromSettings=false;
   if(allowed())install();else a.message("Installation permission was not granted.");
  }else if(prefs.getBoolean("auto",true))check(false);
 }
 void cancel(){
  generation++;
  if(thread!=null)thread.interrupt();
  HttpsURLConnection old=connection;
  if(old!=null)new Thread(old::disconnect).start();
  if(dialog!=null)dialog.dismiss();
 }
 void stop(){visible=false;cancel();}
 boolean current(int id){return id==generation&&!Thread.currentThread().isInterrupted();}
 void post(int id,Runnable r){a.runOnUiThread(()->{if(visible&&current(id))r.run();});}
 void options(){
  cancel();
  dialog=new AlertDialog.Builder(a).setTitle("Updates").setMultiChoiceItems(new String[]{"Check on open","Wi-Fi only for downloads"},
    new boolean[]{prefs.getBoolean("auto",true),prefs.getBoolean("wifi",true)},
    (d,i,on)->prefs.edit().putBoolean(i==0?"auto":"wifi",on).apply())
    .setPositiveButton("Check now",(d,i)->check(true)).setNegativeButton("Close",null).show();
 }
 Network wifi(){
  ConnectivityManager cm=a.getSystemService(ConnectivityManager.class);
  Network net=cm.getActiveNetwork();
  NetworkCapabilities c=cm.getNetworkCapabilities(net);
  return c!=null&&c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)?net:null;
 }
 InputStream open(String path,int id,Network net)throws IOException{
  URL url=new URL(BASE+path);
  for(int hops=0;hops<5;hops++){
   if(!current(id))throw new InterruptedIOException();
   String h=url.getHost();
   if(!url.getProtocol().equals("https")||!(h.equals("github.com")||h.endsWith(".githubusercontent.com")))throw new IOException();
   HttpsURLConnection con=(HttpsURLConnection)(net==null?url.openConnection():net.openConnection(url));
   connection=con;
   con.setConnectTimeout(8000);con.setReadTimeout(15000);
   con.setInstanceFollowRedirects(false);con.setUseCaches(false);con.setRequestProperty("User-Agent","StrataLens-Android");
   if(!current(id))throw new InterruptedIOException();
   int status=con.getResponseCode();
   if(status==200)return new BufferedInputStream(con.getInputStream());
   String next=con.getHeaderField("Location");con.disconnect();
   if(status<300||status>=400||next==null)throw new IOException();
   url=new URL(url,next);
  }
  throw new IOException();
 }
 int installed()throws Exception{return a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionCode;}
 void check(boolean manual){
  cancel();int id=generation;
  if(manual)a.message("Checking GitHub…");
  thread=new Thread(()->{
   try(InputStream in=open("latest/download/update.json",id,null)){
    ByteArrayOutputStream data=new ByteArrayOutputStream();
    for(int ch;(ch=in.read())!=-1;){
     if(data.size()>=8192||!current(id))throw new IOException();
     data.write(ch);
    }
    JSONObject m=new JSONObject(data.toString("UTF-8"));
    int code=m.getInt("code");
    if(code<=installed()){
     if(manual)post(id,()->a.message("You have the latest version."));
     return;
    }
    if(!m.getString("tag").equals("v0."+code)||!m.getString("sha").matches("[0-9a-f]{64}")||
       m.getLong("size")<=0||m.getLong("size")>500000000||m.getLong("patch")<=0||m.getLong("patch")>m.getLong("size"))throw new IOException();
    post(id,()->{available=m;offer(true);});
   }catch(Exception ex){if(manual)post(id,()->a.message("Couldn’t check GitHub. Try again later."));}
  },"Version check");thread.start();
 }
 void offer(boolean patch){
  long bytes=available.optLong(patch?"patch":"size");
  String details=patch?available.optString("notes"):"The smaller update could not be applied. Download the full signed app instead?";
  boolean limited=prefs.getBoolean("wifi",true)&&wifi()==null;
  String info=details+"\n\n"+String.format(Locale.UK,"%.1f MB",bytes/1000000.0)+(limited?" · Wi-Fi unavailable":"");
  TextView body=a.label(info,16,0xffedf6ff);body.setPadding(a.dp(24),a.dp(18),a.dp(24),a.dp(12));
  dialog=new AlertDialog.Builder(a).setTitle("StrataLens "+available.optString("tag")+" available").setView(body)
    .setNegativeButton("Later",null).setPositiveButton("Update",(d,i)->{
     if(!limited){download(patch,false);return;}
     dialog=new AlertDialog.Builder(a).setTitle("Use mobile data once?")
      .setMessage("Wi-Fi is unavailable. Your Wi-Fi preference will stay on for future downloads.")
      .setNegativeButton("Cancel",null).setPositiveButton("Use data",(v,j)->download(patch,true)).show();
    }).show();
  dialog.getWindow().setBackgroundDrawable(a.box(0xf01a2834,24));
  dialog.getButton(-1).setTextColor(a.mint);dialog.getButton(-2).setTextColor(a.soft);
 }
 void verify(File file,JSONObject m)throws Exception{
  MessageDigest digest=MessageDigest.getInstance("SHA-256");
  try(InputStream in=new FileInputStream(file)){
   byte[] buf=new byte[65536];int n;
   while((n=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();digest.update(buf,0,n);}
  }
  StringBuilder hex=new StringBuilder();for(byte b:digest.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
  if(!hex.toString().equals(m.getString("sha")))throw new IOException();
  PackageManager pm=a.getPackageManager();
  PackageInfo next=pm.getPackageArchiveInfo(file.getAbsolutePath(),PackageManager.GET_SIGNATURES);
  PackageInfo ours=pm.getPackageInfo(a.getPackageName(),PackageManager.GET_SIGNATURES);
  if(next==null||!ours.packageName.equals(next.packageName)||next.versionCode!=m.getInt("code")||next.versionCode<=ours.versionCode
     ||ours.signatures==null||ours.signatures.length==0||!Arrays.equals(ours.signatures,next.signatures))throw new IOException();
 }
 void download(boolean patch,boolean allowData){
  cancel();int id=generation;JSONObject m=available;
  dialog=new AlertDialog.Builder(a).setTitle("Updating StrataLens").setMessage("Downloading and verifying… Keep this screen open.")
   .setCancelable(false).setNegativeButton("Cancel",(d,w)->cancel()).show();
  thread=new Thread(()->{
   File tmp=null;
   try{
    boolean only=!allowData&&prefs.getBoolean("wifi",true);
    Network net=only?wifi():null;
    if(only&&net==null)throw new IOException();
    tmp=File.createTempFile("release-",".apk",a.getCacheDir());
    try(DataInputStream in=new DataInputStream(open("download/"+m.getString("tag")+"/StrataLens."+(patch?"patch":"apk"),id,net));
        OutputStream out=new BufferedOutputStream(new FileOutputStream(tmp))){
     if(patch)Patch.apply(a.getApplicationInfo().sourceDir,in,out,m.getLong("size"));
     else Patch.copy(in,out,m.getLong("size"));
    }
    verify(tmp,m);
    if(current(id)&&tmp.renameTo(UpdateFile.apk(a)))post(id,()->{dialog.dismiss();install();});
    else throw new IOException();
   }catch(Exception e){post(id,()->{dialog.dismiss();if(patch)offer(false);else a.message("Couldn’t download or verify update.");});}
   finally{if(tmp!=null)tmp.delete();}
  },"Signed update");thread.start();
 }
 boolean allowed(){return Build.VERSION.SDK_INT<26||a.getPackageManager().canRequestPackageInstalls();}
 void install(){
  try{
   if(!allowed()){
    fromSettings=true;
    a.startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.getPackageName())));
    return;
   }
   a.startActivity(new Intent(Intent.ACTION_INSTALL_PACKAGE,UpdateFile.URI).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
  }catch(Exception e){fromSettings=false;a.message("Android could not open the installer.");}
 }
}
