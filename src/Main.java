package app.stratalens.offline;
import android.app.*;
import android.os.*;
import android.view.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.hardware.Camera;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.media.ExifInterface;
import java.util.*;
import java.io.*;
import java.util.concurrent.*;

@SuppressWarnings("deprecation")
public class Main extends Activity implements TextureView.SurfaceTextureListener {
 final Handler ui=new Handler(Looper.getMainLooper());
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 final int mint=0xff96f5db,soft=0xffc2cfda,ink=0xee0c1620;
 Updates updates; Glass panel,torchGlass; LinearLayout buttons,card; TextureView view; ImageView still; FrameLayout root; TextView state,name,hint,light,action,library;
 View guideView;

 long lastFrameAt;
 int restartAttempts;
 CameraTouch touch;
 ResultCard resultCard;
 ZoomCamera modern;
 boolean legacyOnly;
 boolean connected(){return camera!=null||(modern!=null&&modern.session!=null);}
 Camera camera; volatile Engine engine; boolean active,busy,torch,paused,asked,ready;
 String lastComparison;
 boolean previousEligible;
 long holdAfter;
 Bitmap previewBuffer;
 int serial,last=-1,repeats;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 GradientDrawable box(int color,int radius){
  GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(radius));bg.setColor(color);return bg;
 }
 TextView label(String text,int size,int color){
  TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);v.setIncludeFontPadding(false);return v;
 }
 TextView pill(String text){
  TextView v=label(text,15,Color.WHITE);v.setPadding(dp(18),0,dp(18),0);v.setGravity(Gravity.CENTER);
  v.setBackground(box(ink,26));v.setMinHeight(dp(48));return v;
 }
 void add(View v,int gravity,int width,int height,int margin){
  FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(width,height,gravity);int m=dp(margin);p.setMargins(m,m,m,m);root.addView(v,p);
 }
 void immersive(){
  Window w=getWindow();
  if(Build.VERSION.SDK_INT>=30){
   w.setDecorFitsSystemWindows(false);
   WindowInsetsController bars=w.getInsetsController();
   if(bars!=null){
    bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    bars.hide(WindowInsets.Type.systemBars());
   }
  }else{
   w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
     |View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
     |View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
  }
 }
 @Override public void onWindowFocusChanged(boolean focus){
  super.onWindowFocusChanged(focus);if(focus)immersive();
 }
 void safeTop(View item,int inset){
  FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)item.getLayoutParams();
  int margin=Math.max(dp(18),inset+dp(6));
  if(lp.topMargin!=margin){lp.topMargin=margin;item.setLayoutParams(lp);}
 }
 int previewWidth,previewHeight;
 // Camera2 keeps the surface at the window size. The legacy camera uses an
 // oversized child instead, since its view scale is reserved for pinch zoom.
 void fillPreview(){
  if(modern!=null){
   if(view.getLayoutParams().width!=-1||view.getLayoutParams().height!=-1)
    view.setLayoutParams(new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
   modern.orient();
   return;
  }
  if(previewWidth==0||root.getWidth()==0||root.getHeight()==0)return;
  double scale=Math.max((double)root.getWidth()/previewWidth,(double)root.getHeight()/previewHeight);
  int w=(int)Math.ceil(previewWidth*scale),h=(int)Math.ceil(previewHeight*scale);
  if(view.getLayoutParams().width!=w||view.getLayoutParams().height!=h)
   view.setLayoutParams(new FrameLayout.LayoutParams(w,h,Gravity.CENTER));
 }
 @Override public void onCreate(Bundle saved){
  super.onCreate(saved);updates=new Updates(this);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN|WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  if(Build.VERSION.SDK_INT>=28){
   WindowManager.LayoutParams params=getWindow().getAttributes();
   params.layoutInDisplayCutoutMode=Build.VERSION.SDK_INT>=30?
    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS:WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
   getWindow().setAttributes(params);
  }
  root=new FrameLayout(this);root.setBackgroundColor(0xff081019);setContentView(root);
  immersive();
  view=new TextureView(this);view.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(modern!=null)modern.orient();});add(view,Gravity.CENTER,-1,-1,0);view.setSurfaceTextureListener(this);
  still=new ImageView(this);still.setScaleType(ImageView.ScaleType.FIT_CENTER);still.setBackgroundColor(0xff081019);still.setVisibility(View.GONE);add(still,Gravity.CENTER,-1,-1,0);
  View guide=new View(this){
   Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
   protected void onDraw(Canvas c){
    if(paused)return;
    float s=getWidth()*.39f,x=getWidth()*.5f,y=getHeight()*.5f;
    p.setStrokeWidth(dp(1));p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(0xbbffffff);
    for(int i=0;i<4;i++){
     c.drawLine(x-s+dp(15),y-s,x-s+dp(38),y-s,p);
     c.drawLine(x-s,y-s+dp(15),x-s,y-s+dp(38),p);
     c.drawArc(x-s,y-s,x-s+dp(30),y-s+dp(30),180,90,false,p);c.rotate(90,x,y);
    }
   }
  };
  add(guide,Gravity.CENTER,-1,-1,0);
  guideView=guide;touch=new CameraTouch(this);
  library=pill("◇  STRATALENS");library.setLetterSpacing(.09f);library.setTextColor(mint);
  library.setOnClickListener(v->catalog());library.setContentDescription("StrataLens reference library");
  add(library,Gravity.TOP|Gravity.LEFT,-2,-2,18);
  library.setVisibility(View.GONE);light=pill("");torchGlass=new Glass(light,true);light.setBackground(torchGlass);torchGlass.setLit(false);light.setOnClickListener(v->flash());add(light,Gravity.TOP|Gravity.RIGHT,dp(52),dp(52),18);
  card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
  panel=new Glass(card,false);card.setBackground(panel);card.setPadding(dp(22),dp(16),dp(22),dp(14));
  state=label("STARTING OFFLINE",12,mint);state.setLetterSpacing(.13f);card.addView(state);
  name=label("Preparing library",24,Color.WHITE);name.setTypeface(Typeface.DEFAULT_BOLD);name.setPadding(0,dp(6),0,dp(4));resultCard=new ResultCard(this);
  hint=label("Center one specimen in soft light.",15,soft);card.addView(hint);
  buttons=new LinearLayout(this);buttons.setPadding(0,dp(14),0,0);
  TextView photo=pill("Open photo");photo.setBackground(box(0xff263442,24));
  photo.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*").putExtra(Intent.EXTRA_LOCAL_ONLY,true);try{startActivityForResult(i,1);}catch(Exception e){message("No local photo picker available");}});
  buttons.addView(photo,new LinearLayout.LayoutParams(0,-2,1));buttons.addView(new Space(this),dp(10),1);
  action=pill("Hold");action.setTextColor(0xff081019);action.setBackground(box(mint,24));
  action.setOnClickListener(v->{if(paused){resumeLive();}else if(!connected()){askCamera();}else if(ready){Bitmap b=view.getBitmap();if(b!=null)freeze(touch.visibleFrame(b),true);}guide.invalidate();});
  buttons.addView(action,new LinearLayout.LayoutParams(0,-2,1));card.addView(buttons);
  card.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("StrataLens").setItems(
    new String[]{paused?"Resume camera":!connected()?"Allow camera":"Hold this frame","Open photo","Reference library","Field guide","Updates"},
    (d,i)->{if(i==0)action.performClick();else if(i==1)photo.performClick();else if(i==2)catalog();else if(i==3)guide();else updates.options();}).show());
  if(Build.VERSION.SDK_INT>=26)card.setTooltipText("Tap for options");
  add(card,Gravity.BOTTOM,-1,-2,16);
  root.setOnApplyWindowInsetsListener((v,i)->{
   int top=Build.VERSION.SDK_INT>=28&&i.getDisplayCutout()!=null?i.getDisplayCutout().getSafeInsetTop():0;
   safeTop(light,top);safeTop(library,top);
   return i;
  });
  root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->fillPreview());
  root.requestApplyInsets();
  still.addOnLayoutChangeListener((v,l,t,r,bt,ol,ot,or,ob)->guide.invalidate());
  worker.execute(()->{try{
    Engine e=new Engine(getApplicationContext());engine=e;ui.post(()->{if(!paused&&(modern==null||connected()))prompt();schedule();});
   }catch(Throwable e){error(e,"Library unavailable","Free some storage and reopen StrataLens.");}});
 }
 void message(String m){Toast.makeText(this,m,Toast.LENGTH_SHORT).show();}
 void status(String s,String n,String h){resultCard.clear();state.setText(s);name.setText(n);hint.setText(h);hint.setVisibility(connected()&&!paused?View.GONE:View.VISIBLE);}
 void prompt(){
  buttons.setVisibility(!connected()?View.VISIBLE:View.GONE);
  library.setVisibility(!connected()?View.VISIBLE:View.GONE);
  light.setVisibility(connected()?View.VISIBLE:View.GONE);
  if(!connected()){status("PHOTO MODE","Camera unavailable","Allow camera access or open a photo.");action.setText("Camera");}
  else if(engine!=null){status("SCANNING","Hold steady","Fill the frame with one crystal or fossil.");action.setText("Hold");}
 }
 void error(Throwable e,String n,String h){android.util.Log.e("StrataLens",n,e);ui.post(()->status("STRATALENS",n,h));}
 @Override protected void onStart(){super.onStart();updates.start();}
 @Override protected void onStop(){updates.stop();super.onStop();}
 @Override protected void onResume(){super.onResume();active=true;if(!paused){if(!asked||checkSelfPermission("android.permission.CAMERA")==0)askCamera();else prompt();}}
 @Override protected void onPause(){active=false;release();super.onPause();}
 @Override protected void onDestroy(){
  worker.execute(()->{try{if(engine!=null)engine.session.close();}catch(Exception ignored){}});worker.shutdown();super.onDestroy();
 }
 void askCamera(){
  if(checkSelfPermission("android.permission.CAMERA")!=PackageManager.PERMISSION_GRANTED){
   if(!asked){asked=true;requestPermissions(new String[]{"android.permission.CAMERA"},9);}
   else {prompt();startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
  }else open();
 }
 @Override public void onRequestPermissionsResult(int code,String[] p,int[] result){
  if(result.length>0&&result[0]==PackageManager.PERMISSION_GRANTED)open();else prompt();
 }
 void open(){
  if(!active||paused||modern!=null||camera!=null||!view.isAvailable()||checkSelfPermission("android.permission.CAMERA")!=0)return;
  if(Build.VERSION.SDK_INT>=30&&!legacyOnly){
   modern=new ZoomCamera(this);
   try{
    if(modern.start()){
     ZoomCamera opening=modern;
     ui.postDelayed(()->{if(modern==opening&&!connected())opening.fail();},4500);
     return;
    }
   }catch(Exception e){android.util.Log.w("StrataLens","Camera2 unavailable",e);}
   modern.close();modern=null;legacyOnly=true;
  }
  try{
   Camera.CameraInfo info=new Camera.CameraInfo();int id=0;
   for(int i=0;i<Camera.getNumberOfCameras();i++){Camera.getCameraInfo(i,info);if(info.facing==Camera.CameraInfo.CAMERA_FACING_BACK){id=i;break;}}
   Camera.getCameraInfo(id,info);camera=Camera.open(id);
   Camera.Parameters params=camera.getParameters();Camera.Size best=null;double cost=Double.MAX_VALUE;
   for(Camera.Size size:params.getSupportedPreviewSizes()){
    double c=Math.abs(size.width-1920)+Math.abs(size.height-1080);
    if(c<cost){cost=c;best=size;}
   }
   params.setPreviewSize(best.width,best.height);
   if(params.getSupportedFocusModes().contains("continuous-picture"))params.setFocusMode("continuous-picture");
   camera.setParameters(params);
   int degrees=getWindowManager().getDefaultDisplay().getRotation()*90;
   boolean front=info.facing==Camera.CameraInfo.CAMERA_FACING_FRONT;
   int rot=front?(360-(info.orientation+degrees)%360)%360:(info.orientation-degrees+360)%360;camera.setDisplayOrientation(rot);
   int w=rot%180==0?best.width:best.height,h=rot%180==0?best.height:best.width;
   previewWidth=w;previewHeight=h;fillPreview();
   camera.setPreviewTexture(view.getSurfaceTexture());camera.startPreview();touch.attach(rot,front);
   previewStarted();
  }catch(Exception e){release();prompt();android.util.Log.w("StrataLens","Preview",e);}
 }
 void previewStarted(){
  lastFrameAt=SystemClock.uptimeMillis();ui.removeCallbacks(checkPreview);ui.postDelayed(checkPreview,3000);
  prompt();schedule();
 }
 void flash(){
  if(modern!=null){if(connected())modern.toggle();return;}
  if(camera==null)return;
  try{Camera.Parameters p=camera.getParameters();
   if(p.getSupportedFlashModes()==null||!p.getSupportedFlashModes().contains("torch")){message("No torch on this camera");return;}
   p.setFlashMode(torch?"off":"torch");camera.setParameters(p);torch=!torch;torchGlass.setLit(torch);
  }catch(Exception e){message("Light unavailable");}
 }
 void release(){
  ui.removeCallbacks(checkPreview);touch.detach();
  ui.removeCallbacks(scan);ready=false;last=-1;repeats=0;
  if(!paused)serial++;
  if(modern!=null){ZoomCamera old=modern;modern=null;old.close();}
  if(camera!=null){try{camera.stopPreview();}catch(Exception ignored){}camera.release();camera=null;}
  torch=false;torchGlass.setLit(false);torchGlass.update(null);if(!paused)panel.update(null);
 }
 public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){open();}
 public void onSurfaceTextureUpdated(SurfaceTexture s){
  if(connected()&&active&&!paused){ready=true;lastFrameAt=SystemClock.uptimeMillis();restartAttempts=0;}
 }
 // A stalled preview and an intentional hold are different states. Recover only
 // an active camera that has stopped delivering new frames.
 final Runnable checkPreview=new Runnable(){
  public void run(){
   if(!connected()||!active||paused)return;
   if(SystemClock.uptimeMillis()-lastFrameAt>=3000){
    boolean retry=restartAttempts++==0;
    if(modern!=null)legacyOnly=true;
    release();
    if(retry)open();
    else{prompt();status("CAMERA","Preview stopped","Tap Camera to reconnect.");}
   }else ui.postDelayed(this,1000);
  }
 };
 public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){
  if(modern!=null&&modern.size!=null){
   // TextureView resets the default buffer when its window changes size.
   s.setDefaultBufferSize(modern.size.getWidth(),modern.size.getHeight());
   modern.orient();
  }
 }
 public boolean onSurfaceTextureDestroyed(SurfaceTexture s){release();return true;}
 void schedule(){ui.removeCallbacks(scan);if(active&&!paused&&connected()&&engine!=null)ui.postDelayed(scan,350);}
 final Runnable scan=()->{
  if(!ready||busy||touch.pinching||touch.pending||(modern!=null&&modern.settling())||root.getWidth()==0){schedule();return;}
  // Keep the exact preview that supplied the classifier crop. Never read the
  // camera again to display a result after inference has completed.
  if(previewBuffer==null||previewBuffer.getWidth()!=previewWidth||previewBuffer.getHeight()!=previewHeight)
   previewBuffer=Bitmap.createBitmap(previewWidth,previewHeight,Bitmap.Config.ARGB_8888);
  Bitmap b=view.getBitmap(previewBuffer);
  if(b!=null){
   b=touch.visibleFrame(b);
   Bitmap reduced=Bitmap.createScaledBitmap(b,22,Math.max(1,22*b.getHeight()/b.getWidth()),true);
   panel.update(reduced);torchGlass.update(reduced);
   ready=false;
   analyze(modelInput(b),b);
  }else schedule();
 };
 int scanEdge(Bitmap b){
  // getBitmap reads the full stream before the view's centre crop.
  float displayed=view.getWidth()*(modern==null?1f:view.getScaleX());
  return Math.max(1,Math.round(.78f*root.getWidth()*b.getWidth()/Math.max(1f,displayed)));
 }
 Bitmap modelInput(Bitmap b){
  Bitmap crop=square(b,scanEdge(b));
  // Filter fine detail before reducing a high-resolution scan to model size.
  if(crop.getWidth()>448)crop=Bitmap.createScaledBitmap(crop,448,448,true);
  return Bitmap.createScaledBitmap(crop,224,224,true);
 }
 Bitmap square(Bitmap b,int edge){
  int s=Math.min(edge,Math.min(b.getWidth(),b.getHeight()));
  return Bitmap.createBitmap(b,(b.getWidth()-s)/2,(b.getHeight()-s)/2,s,s);
 }
 void displayFrame(Bitmap image,boolean automatic){
  previewBuffer=null;
  still.setScaleType(automatic?ImageView.ScaleType.CENTER_CROP:ImageView.ScaleType.FIT_CENTER);
  buttons.getChildAt(0).setVisibility(automatic?View.GONE:View.VISIBLE);
  buttons.getChildAt(1).setVisibility(automatic?View.GONE:View.VISIBLE);
  paused=true;serial++;release();buttons.setVisibility(View.VISIBLE);library.setVisibility(automatic?View.GONE:View.VISIBLE);action.setText("Resume");light.setVisibility(View.GONE);
  panel.update(Bitmap.createScaledBitmap(image,18,18,true));still.setImageBitmap(image);still.setVisibility(View.VISIBLE);root.getChildAt(2).invalidate();
 }
 void freeze(Bitmap b,boolean fromCamera){
  Bitmap image=fromCamera?square(b,scanEdge(b)):b;
  displayFrame(image,false);
  status("OFFLINE","Comparing…","Looking for similar references.");
  analyze(image,null);
 }
 void resumeLive(){
  holdAfter=SystemClock.uptimeMillis()+1800;
  buttons.getChildAt(0).setVisibility(View.VISIBLE);
  buttons.getChildAt(1).setVisibility(View.VISIBLE);
  paused=false;panel.update(null);serial++;still.setImageDrawable(null);still.setVisibility(View.GONE);light.setVisibility(View.VISIBLE);root.getChildAt(2).invalidate();askCamera();
  if(modern==null)prompt();else{buttons.setVisibility(View.GONE);status("SCANNING","Hold steady","");}
 }
 void analyze(Bitmap b,Bitmap source){
  int ticket=serial;busy=true;
  worker.execute(()->{
   try{
    Matcher.Match result=engine.scan(b);
    ui.post(()->{busy=false;if(ticket==serial)show(result,source);schedule();});
   }catch(Throwable e){ui.post(()->{busy=false;if(ticket==serial)status("OFFLINE","Scan unavailable","Reopen StrataLens and try again.");schedule();});android.util.Log.e("StrataLens","Scan",e);}
  });
 }
 void show(Matcher.Match m){show(m,null);}
 void confirmMatch(){
  card.performHapticFeedback(Build.VERSION.SDK_INT>=30?HapticFeedbackConstants.CONFIRM:HapticFeedbackConstants.VIRTUAL_KEY);
 }
 // Keep archive keys stable for evaluation, but use English names in search and links.
 static String displayName(String key){
  switch(key){
   case "Credit":return "Creedite";
   case "Cancrinit":return "Cancrinite";
   case "Nagiagit":return "Nagyágite";
   case "Silvin":return "Sylvite";
   case "Adular":return "Adularia";
   case "Cornelian":return "Carnelian";
   default:return key;
  }
 }
 void show(Matcher.Match m,Bitmap source){
  if(source!=null&&(paused||!active))return;
  if(m==null||(m.pair<0&&m.fieldHint<0&&m.compareFirst<0&&!m.expanded&&!m.tooth&&!m.crystal&&(m.similarity<.38f||m.score<.32f))){last=-1;repeats=0;previousEligible=false;status(paused?"STILL IMAGE":"SCANNING","No clear match","Try soft light and a plain background.");return;}
  int k=m.pair>=0?engine.matcher.names.length+m.pair:m.top[0];
  String track=m.comparison;
  if(m.fieldHint>=0){k=m.fieldHint;track="field";}
  if(m.compareFirst>=0){k=m.compareFirst;track="compare"+m.compareSecond;}
  repeats=k==last&&java.util.Objects.equals(lastComparison,track)?repeats+1:1;last=k;lastComparison=track;
  boolean eligible=m.pair>=0||(m.strong()&&engine.matcher.counts[k]>=5);
  boolean stable=eligible&&previousEligible&&repeats>=2;
  previousEligible=eligible;
  boolean lock=!paused&&source!=null&&stable&&active&&!touch.pinching&&!touch.pending&&SystemClock.uptimeMillis()>=holdAfter;
  if(!paused&&repeats<2){status("SCANNING","Hold steady","Checking another frame.");return;}
  String[] n=engine.matcher.names;
  if(m.compareFirst>=0){
   resultCard.options(displayName(n[k]),displayName(n[m.compareSecond]));return;
  }
  if(m.fieldHint>=0)resultCard.show(displayName(n[k]),m,false,false);
  else if(m.pair>=0)resultCard.show(m.comparison,m,true,false);
  else if(m.tooth)resultCard.show(m.comparison==null?"Shark tooth":m.comparison,m,eligible,true);
  else if(eligible||m.crystal||m.consensus||m.supportingPhotos>=6)
   resultCard.show(displayName(n[k]).replace("Fossil · ",""),m,eligible,n[k].startsWith("Fossil · "));
  else {status("UNCERTAIN","Try another angle","Similar · "+displayName(n[k])+", "+displayName(n[m.top[1]])+", "+displayName(n[m.top[2]]));return;}
  if(lock&&resultCard.current!=null){
   displayFrame(source,true);
   confirmMatch();
  }
 }
 @Override protected void onActivityResult(int req,int result,Intent data){
  super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;
  Uri u=data.getData();
  try{
   BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
   try(InputStream in=getContentResolver().openInputStream(u)){BitmapFactory.decodeStream(in,null,o);}
   if(o.outWidth<1)throw new IOException();
   o.inJustDecodeBounds=false;o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>1600)o.inSampleSize*=2;
   Bitmap b;try(InputStream in=getContentResolver().openInputStream(u)){b=BitmapFactory.decodeStream(in,null,o);}
   if(b==null)throw new IOException();
   try(InputStream in=getContentResolver().openInputStream(u)){
    int r=new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);
    Matrix mat=new Matrix();mat.postRotate(r==6?90:r==3?180:r==8?270:0);
    b=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),mat,true);
   }catch(Exception ignored){}
   freeze(b,false);
  }catch(Exception e){message("Could not open image");}
 }
 void catalog(){
  if(engine==null){message("Loading references…");return;}
  Matcher m=engine.matcher;
  LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(22),dp(14),dp(22),0);
  body.addView(label((m.names.length+m.shoreLabels.length)+" labels  ·  "+(m.associations.length-1)+" combinations  ·  "+(m.labels.length+m.extra+m.additional+m.shoreCount+m.extraLabels.length+m.naturalIds.length+m.fieldIds.length+m.review.labels.length)+" references\nVisual suggestions only. Look-alikes, treatments and authenticity require physical checks.",15,soft));
  EditText search=new EditText(this);search.setHint("Find a label");search.setSingleLine();body.addView(search);
  ListView list=new ListView(this);ArrayList<String> rows=new ArrayList<>();
  for(int i=0;i<m.names.length;i++)rows.add((m.names[i].equals("Barite")?"Baryte / Barite":displayName(m.names[i]))+"  ·  "+(m.counts[i]+m.extraCounts[i]+m.naturalCounts[i]));
  for(String label:m.shoreLabels)rows.add(label+"  ·  coastal fossil");
  for(int i=0;i<m.associations.length;i++)rows.add(m.associations[i].replace("Baryte","Baryte / Barite")+"  ·  "+m.specimens[i]+" field or museum");
  ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,rows);list.setAdapter(adapter);body.addView(list,-1,Math.min(dp(310),root.getHeight()/3));
  search.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){adapter.getFilter().filter(s);}
   public void afterTextChanged(android.text.Editable e){}
  });
  new AlertDialog.Builder(this).setTitle("Reference library").setView(body).setPositiveButton("Close",null).setNegativeButton("Field guide",(d,i)->guide()).setNeutralButton("Credits",(d,i)->credits()).show();
 }
 void guide(){
  ScrollView scroll=new ScrollView(this);
  LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
  body.setPadding(dp(24),dp(12),dp(24),dp(16));scroll.addView(body);
  body.addView(label("FIELD GUIDE",13,mint));
  body.addView(label("Minerals together",25,Color.WHITE));
  body.addView(label("\nStart with the whole specimen in soft light. If crystals grow on a different surface, move closer until the crystals fill the centre. Then scan the exposed base separately. A + sign means a similar reference contains both minerals. One may be hidden in your view.\n",16,soft));
  body.addView(label("Baryte (barite) + calcite",19,mint));
  body.addView(label("Look for flat blades spreading into fans or rosettes over a lining of angled crystals. Baryte is unusually heavy for its size. Calcite can form slanted blocks or pointed crystals. Shape alone cannot confirm either mineral.\n",16,soft));
  body.addView(label("Fossil shapes",25,Color.WHITE));
  body.addView(label("Compare symmetry, ribs and growth lines. Turn the specimen to see the edge and underside. Modern shells can look similar.\n",16,soft));
  String[] files={"1055366642","1826404617","2243047579"};
  String[] titles={"Euhoplites · ammonite","Actinoceramus · bivalve","Chlamys · bivalve"};
  String[] notes={
   "Follow the ribs from the inner coil toward the edge. Check the outer rim for knobs or grooves. A broken arc may show only a few ribs.",
   "Look for a raised beak and curved growth lines nested around it. Check the hinge side before comparing the outline.",
   "Look for a fan of ribs spreading outward from the hinge. Compare with the curved growth lines in the previous specimen."};
  for(int i=0;i<3;i++){
   try(InputStream stream=getAssets().open(files[i]+".jpg")){
    ImageView pic=new ImageView(this);pic.setAdjustViewBounds(true);pic.setImageBitmap(BitmapFactory.decodeStream(stream));
    pic.setContentDescription(titles[i]);body.addView(pic,-1,-2);
   }catch(IOException ignored){}
   body.addView(label("\n"+titles[i],19,mint));body.addView(label(notes[i]+"\n",16,soft));
  }
  body.addView(label("Other finds",20,mint));
  body.addView(label("Belemnite guards taper to a point and may have a hollow at the broad end. Pyrite can coat a fossil, so a metallic match may describe the coating. Photograph the outline and a second angle in diffuse light.\n\nLeave fragile specimens intact. Record where you found them and the surrounding rock.\n\nMuseum specimens © The Trustees of the Natural History Museum, London. Euhoplites photo by Zoe Hughes. CC BY 4.0. Full records in Credits.",15,soft));
  new AlertDialog.Builder(this).setView(scroll).setPositiveButton("Close",null).show();
 }
 void credits(){
  StringBuilder t=new StringBuilder();
  for(String f:new String[]{"Credits.txt","Selenite.txt","Fossils.tsv","Apache.txt","ORT.txt","ThirdParty.txt"}){
   try(BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open(f)))){String line;while((line=r.readLine())!=null)t.append(line).append('\n');}catch(IOException ignored){}
  }
  new AlertDialog.Builder(this).setTitle("Sources & licenses").setMessage(t).setPositiveButton("Close",null).show();
 }
}
