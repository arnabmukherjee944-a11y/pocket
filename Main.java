package in.pocket.local;
import android.app.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.text.*;
import android.webkit.*;
import android.util.AtomicFile;
import java.io.*;
import java.util.*;
import java.text.*;
import java.math.*;
public class Main extends Activity{
 static final int BG=0xff101429,G=0xffbbaaff,W=0xfff6f5ff,M=0xffb8bed9,C=0xff242b49;
 boolean passwordPage;
 WebView wallet;
 FrameLayout shell;
 SideMenu drawer;
 final Coach.Chat chat=new Coach.Chat();
 Runnable back;
 boolean showClosed;
 Ledger l; Vault v; AtomicFile file;LinearLayout page;int id=-1,style,epoch;boolean hidden;
 Handler h=new Handler(Looper.getMainLooper());Runnable timeout=()->lock();
 int dp(int a){return Math.round(a*getResources().getDisplayMetrics().density);}
 public void onCreate(Bundle b){
  super.onCreate(b);
  if(Build.VERSION.SDK_INT>=33)ModernBack.install(this);
  // A task launched by an older build can retain the previous exclusion flag.
  try{
   for(ActivityManager.AppTask task:getSystemService(ActivityManager.class).getAppTasks())
    if(task.getTaskInfo().id==getTaskId())task.setExcludeFromRecents(false);
  }catch(RuntimeException ignored){/* New tasks also use the manifest default. */}
  file=new AtomicFile(new File(getNoBackupFilesDir(),"pocket.dat"));
  style=getPreferences(0).getInt("layout_v2",2);
 }
 boolean returning=true;
 public void onPause(){returning=true;clearSession();super.onPause();}
 public void onResume(){super.onResume();if(returning){returning=false;lock();}}
 public void onDestroy(){epoch++;resetExit();cancelBio();h.removeCallbacks(timeout);disposeWallet();super.onDestroy();}
 void disposeWallet(){
  if(wallet==null)return;
  if(wallet.getParent()!=null)((ViewGroup)wallet.getParent()).removeView(wallet);
  wallet.destroy();wallet=null;
 }
 void addWallet(LinearLayout parent,int height){
  // The native poster and live renderer share one measured 4:3 viewport.
  FrameLayout frame=new FrameLayout(this){
   @Override protected void onMeasure(int widthSpec,int heightSpec){
    int width=Math.min(MeasureSpec.getSize(widthSpec),dp(height)*4/3);
    super.onMeasure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),
      MeasureSpec.makeMeasureSpec(width*3/4,MeasureSpec.EXACTLY));
   }
  };
  LinearLayout.LayoutParams box=new LinearLayout.LayoutParams(-1,dp(height));
  box.gravity=Gravity.CENTER_HORIZONTAL;parent.addView(frame,box);
  ImageView poster=new ImageView(this);
  poster.setImageResource(getResources().getIdentifier("wallet_start","drawable",getPackageName()));
  poster.setScaleType(ImageView.ScaleType.FIT_CENTER);
  frame.addView(poster,new FrameLayout.LayoutParams(-1,-1));
  poster.setContentDescription("Tap the wallet for another quote");
  poster.setOnClickListener(a->nextQuote());
  if(!android.animation.ValueAnimator.areAnimatorsEnabled())return;
  // Let the first native layout finish before WebView initialization.
  frame.postOnAnimation(()->{
   if(!frame.isAttachedToWindow())return;
   try{
    WebView web=new WebView(this);wallet=web;
    web.setBackgroundColor(BG);
    web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    WebSettings settings=web.getSettings();
    settings.setSupportZoom(false);settings.setUseWideViewPort(false);
    web.setVerticalScrollBarEnabled(false);web.setHorizontalScrollBarEnabled(false);
    web.setOverScrollMode(View.OVER_SCROLL_NEVER);
    settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);
    settings.setBlockNetworkLoads(true);settings.setJavaScriptEnabled(true);
    web.setWebViewClient(new WebViewClient(){
     public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return true;}
     public boolean onRenderProcessGone(WebView view,RenderProcessGoneDetail detail){
      if(wallet==view){poster.setVisibility(View.VISIBLE);disposeWallet();}return true;
     }
    });
    web.setWebChromeClient(new WebChromeClient(){
     public void onReceivedTitle(WebView view,String text){
      if(wallet!=view)return;
      if("fallback".equals(text)){
       poster.setVisibility(View.VISIBLE);
       view.post(()->{if(wallet==view)disposeWallet();});
      }else if("ready".equals(text)){
       view.postVisualStateCallback(1,new WebView.VisualStateCallback(){
        public void onComplete(long id){
         if(wallet!=view)return;
         view.postOnAnimation(()->view.postOnAnimation(()->{
          if(wallet!=view||!view.isAttachedToWindow())return;
          poster.setVisibility(View.INVISIBLE);
          view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
          view.setContentDescription("Wallet. Tap to flip the coin or drag to turn.");
          view.evaluateJavascript("window.startWallet && window.startWallet()",null);
         }));
        }
       });
      }
     }
    });
    frame.addView(web,0,new FrameLayout.LayoutParams(-1,-1));
    frame.postDelayed(()->{if(wallet==web&&poster.getVisibility()==View.VISIBLE)disposeWallet();},8000);
    web.loadUrl("file:///android_asset/wallet.html#poster");
   }catch(RuntimeException ex){disposeWallet();}
  });
 }
 String appVersion(){
  try{return "Pocket v"+getPackageManager().getPackageInfo(getPackageName(),0).versionName;}
  catch(android.content.pm.PackageManager.NameNotFoundException ex){return "Pocket";}
 }
 public void onUserInteraction(){super.onUserInteraction();reset();}
 void reset(){h.removeCallbacks(timeout);if(v!=null)h.postDelayed(timeout,120000);}
 void screen(){
  if(drawer!=null)drawer.detach();
  if(discardDialog!=null){discardDialog.dismiss();discardDialog=null;}
  if(calendarDialog!=null){calendarDialog.dismiss();calendarDialog=null;}
  resetExit();cancelBio();disposeWallet();back=null;
  shell=new FrameLayout(this);shell.setBackgroundColor(BG);
  shell.setOnApplyWindowInsetsListener((a,i)->{
   int bottom=i.getSystemWindowInsetBottom();
   if(Build.VERSION.SDK_INT>=30)bottom=Math.max(bottom,i.getInsets(WindowInsets.Type.ime()).bottom);
   a.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),bottom);return i;
  });
  ScrollView s=new ScrollView(this);s.setBackgroundColor(BG);s.setFillViewport(true);
  page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(20),dp(18),dp(20),dp(32));s.addView(page);shell.addView(s);setContentView(shell);
 }
 GradientDrawable bg(int color){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(18));return g;}
 <T extends View>T put(LinearLayout p,T a){
  LinearLayout.LayoutParams z=new LinearLayout.LayoutParams(p.getOrientation()==1?-1:0,-2,p.getOrientation()==1?0:1);
  z.setMargins(dp(2),dp(4),dp(2),dp(4));p.addView(a,z);return a;
 }
 LinearLayout row(){return put(page,new LinearLayout(this));}
 TextView label(LinearLayout p,String str,int size,int color){
  TextView t=put(p,new TextView(this));t.setText(str);t.setTextSize(size);t.setTextColor(color);if(size>=20)t.setTypeface(Typeface.create("sans-serif-medium",0));return t;
 }
 void title(String str){label(page,str,28,W);}
 void hint(String str){label(page,str,15,M);}
 void btn(LinearLayout p,String str,boolean active,Runnable r){
  TextView t=label(p,str,15,active?BG:W);t.setGravity(17);t.setPadding(dp(5),dp(10),dp(5),dp(10));t.setMinHeight(dp(50));t.setBackground(bg(active?G:C));t.setFocusable(true);t.setOnClickListener(a->r.run());
 }
 EditText input(String str,int type){
  EditText e=put(page,new EditText(this));e.setSingleLine(true);e.setHint(str);e.setHintTextColor(M);e.setTextColor(W);e.setInputType(type);e.setMinHeight(dp(56));e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);return e;
 }
 void msg(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 EditText passwordField(String caption){
  LinearLayout line=row();line.setGravity(Gravity.CENTER_VERTICAL);
  EditText e=put(line,new EditText(this));e.setSingleLine(true);e.setHint(caption);
  e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
  e.setTextColor(W);e.setHintTextColor(M);e.setMinHeight(dp(56));e.setTypeface(Typeface.DEFAULT);
  e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
  e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
  ImageButton eye=new ImageButton(this){
   final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
   protected void onDraw(Canvas c){
    super.onDraw(c);c.save();c.translate(getWidth()/2f,getHeight()/2f);
    float d=getResources().getDisplayMetrics().density;c.scale(d,d);
    pen.setColor(G);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.8f);pen.setStrokeCap(Paint.Cap.ROUND);
    Path p=new Path();p.moveTo(-11,0);p.cubicTo(-5,-10,5,-10,11,0);p.cubicTo(5,10,-5,10,-11,0);p.close();
    c.drawPath(p,pen);c.drawCircle(0,0,3,pen);
    if(isSelected())c.drawLine(-10,-10,10,10,pen);c.restore();
   }
  };
  eye.setBackground(bg(C));line.addView(eye,new LinearLayout.LayoutParams(dp(48),dp(48)));
  eye.setContentDescription("Show "+caption.toLowerCase(Locale.ENGLISH));
  eye.setOnClickListener(a->{
   if(!e.isEnabled())return;
   int start=e.getSelectionStart(),end=e.getSelectionEnd();boolean show=!eye.isSelected();
   eye.setSelected(show);eye.invalidate();
   e.setTransformationMethod(show?null:android.text.method.PasswordTransformationMethod.getInstance());
   if(start>=0&&end>=0)e.setSelection(start,end);
   eye.setContentDescription((show?"Hide ":"Show ")+caption.toLowerCase(Locale.ENGLISH));
  });
  e.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){}
   public void afterTextChanged(Editable s){
    if(s.length()==0&&eye.isSelected())e.post(()->{
     if(e.length()==0&&eye.isSelected()){
      eye.setSelected(false);eye.invalidate();eye.setContentDescription("Show "+caption.toLowerCase(Locale.ENGLISH));
      e.setTransformationMethod(android.text.method.PasswordTransformationMethod.getInstance());
     }
    });
   }
  });
  return e;
 }
 static final String[] QUOTES={
  "Your cart can wait. It has nowhere to be.",
  "Free delivery is a funny reason to spend ₹499.",
  "Save a little today. Future you has expensive taste.",
  "A sale is only a saving if it was on the list.",
  "Your bank balance remembers every ‘just this once’.",
  "Give your savings a payday too.",
  "The best thing in your cart might be the remove button.",
  "My money talks. Mostly it says ‘auto-renewed’.",
  "Small savings add up. So do extra toppings.",
  "Your emergency fund hopes to stay bored.",
  "Yesterday’s leftover change is today’s chai.",
  "A budget is a wish list with a calculator.",
  "Put a little away before your weekend makes plans.",
  "The cheapest subscription is the one you forgot to start.",
  "Give that impulse buy a night to sleep on it.",
  "A free trial deserves a calendar reminder.",
  "The rent is due every month. Bold of it to be so consistent.",
  "Payday is a great day to make plans for day 29.",
  "If you saved ₹300 on a ₹900 order, log the ₹600.",
  "A bargain in the wrong size still takes up cupboard space.",
  "Name your savings goal. ‘Goa’ is easier to root for than ‘Account 2’.",
  "Your budget can include dessert. Just give it a line.",
  "A shopping list is a tiny bodyguard for your wallet.",
  "When the bill is split, send the reminder while everyone remembers the starters.",
  "A cashback offer is a terrible shopping list.",
  "Give every recurring charge an annual job interview.",
  "The best souvenir is a trip you’ve already paid for.",
  "Before you upgrade, ask what the old one stopped doing.",
  "A group trip starts with a group chat. Fund yours before the 900th message.",
  "One tap to pay. One more to record it.",
  "The cheapest gym membership is the one you actually use.",
  "Your future self called. The rainy-day fund came in handy.",
  "Check the price per kilo. Packaging has a talent for theatre.",
  "An empty fridge is an expensive way to open a delivery app.",
  "If a sale ends tonight, let it. There’s always another Tuesday.",
  "Try the 24-hour cart. Half the stuff loses its charm by breakfast.",
  "Annual fees love surprise parties. Put them on the calendar.",
  "A ₹100 habit has a much bigger monthly personality.",
  "The best time to split a cab fare is before the chat goes quiet.",
  "Count the delivery fee. It came to dinner too.",
  "Put a price on the whole hobby. The starter kit has friends.",
  "Check your statement for subscriptions that outlasted the show.",
  "A little fun money keeps the budget from feeling like homework.",
  "A spare tyre is boring right up until the puncture.",
  "Your wallet can say ‘maybe next month’ in any language.",
  "Try shopping in your cupboard before buying another black T-shirt.",
  "The receipt is short. The EMI is a long read.",
  "Saving for a phone? Give the old one a victory lap.",
  "A missed target is a reason to adjust the plan, not bin it.",
  "If you can remember your UPI PIN, you can remember to log the chai."
 };
 TextView quote;
 void nextQuote(){
  if(quote==null)return;
  android.content.SharedPreferences prefs=getPreferences(0);
  int last=prefs.getInt("lastQuote",-1);
  long all=(1L<<QUOTES.length)-1,remaining=prefs.getLong("unreadQuotes",all)&all;
  if(remaining==0)remaining=all;
  long choices=last<0?remaining:remaining&~(1L<<last);
  if(choices==0)choices=remaining;
  int skip=java.util.concurrent.ThreadLocalRandom.current().nextInt(Long.bitCount(choices));
  while(skip-->0)choices&=choices-1;
  int n=Long.numberOfTrailingZeros(choices);
  prefs.edit().putInt("lastQuote",n).putLong("unreadQuotes",remaining&~(1L<<n)).apply();
  quote.animate().cancel();quote.setText("“"+QUOTES[n]+"”");quote.setAlpha(.45f);quote.animate().alpha(1f).setDuration(230).start();
 }
 void clearSession(){
  epoch++;if(v!=null)v.clear();v=null;l=null;id=-1;reset();screen();
  passwordPage=false;quote=null;chat.clear();
 }
 void lock(){
  clearSession();
  boolean fresh=!file.getBaseFile().exists()&&!new File(file.getBaseFile()+".bak").exists();
  int w=getResources().getConfiguration().screenWidthDp,hgt=getResources().getConfiguration().screenHeightDp;
  boolean wide=w>=540&&w>hgt,compact=hgt<700||w<340;
  boolean biometric=!fresh&&Bio.enabled(this);
  page.setPadding(dp(18),dp(compact?8:18),dp(18),dp(compact?10:24));
  page.setGravity(Gravity.CENTER);
  LinearLayout art=page,copy=page;
  if(wide){
   page.setOrientation(LinearLayout.HORIZONTAL);
   art=put(page,new LinearLayout(this));copy=put(page,new LinearLayout(this));
   art.setOrientation(LinearLayout.VERTICAL);copy.setOrientation(LinearLayout.VERTICAL);
  }
  label(art,"Pocket",compact?21:24,G).setGravity(Gravity.CENTER);
  if(!wide)art.addView(new Space(this),new LinearLayout.LayoutParams(1,0,1));
  int available=wide?hgt-125:hgt-(biometric?480:420);
  int height=Math.min(260,Math.max(96,Math.min(available,(wide?w/2-22:w-36)*3/4)));
  addWallet(art,height);
  TextView headline=label(copy,fresh?"Welcome to Pocket":"Welcome back",compact?23:30,W);
  headline.setGravity(Gravity.CENTER);headline.setPadding(0,dp(compact?4:12),0,0);
  quote=label(copy,"",compact?16:18,W);quote.setGravity(Gravity.CENTER);
  quote.setPadding(dp(10),dp(2),dp(10),0);quote.setMinLines(2);
  quote.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  quote.setOnClickListener(a->nextQuote());nextQuote();
  if(!wide)copy.addView(new Space(this),new LinearLayout.LayoutParams(1,0,1));
  if(biometric)btn(copy,"Unlock with biometrics",true,()->promptBio(false));
  btn(copy,fresh?"Get started":biometric?"Use password":"Unlock Pocket",!biometric,()->password(fresh));
  label(copy,appVersion()+"   ·   Encrypted on this device",14,M).setGravity(Gravity.CENTER);
 }
 void password(boolean fresh){
  passwordPage=true;screen();
  btn(row(),"‹  Back",false,this::lock);
  label(page,"◒   Pocket",20,G);hint(" ");title(fresh?"Set a password":"Welcome back");
  hint(fresh?"Use at least 10 characters. Your records stay on this phone. Losing the password or uninstalling Pocket means losing your records.":"Enter your password to open Pocket.");
  EditText pw=passwordField("Password"),again=fresh?passwordField("Repeat password"):null;
  TextView status=label(page,"",14,G);
  btn(page,fresh?"Create private ledger":"Unlock",true,()->{
   if(!pw.isEnabled())return;
   if(fresh&&(pw.length()<10||!TextUtils.equals(pw.getText(),again.getText()))){status.setText("Use 10 or more characters and match both passwords.");return;}
   char[] pass=new char[pw.length()];pw.getText().getChars(0,pass.length,pass,0);pw.setText("");if(fresh)again.setText("");pw.setEnabled(false);
   status.setText("Opening…");int turn=epoch;
   new Thread(()->{
    try{
     byte[] bytes=fresh?null:file.readFully();Vault key=new Vault(pass,bytes);
     Ledger loaded=fresh?new Ledger():key.read(bytes);
     runOnUiThread(()->{if(turn!=epoch){key.clear();return;}passwordPage=false;v=key;l=loaded;if((fresh||loaded.plan.needsUpgrade)&&!save()){lock();return;}reset();home();});
    }catch(Exception ex){runOnUiThread(()->{if(turn==epoch){pw.setEnabled(true);status.setText(fresh?"Setup failed. Try again.":"Check your password. Unable to open records.");}});}
   }).start();
  });
 }
 boolean save(){
  return save(l);
 }
 boolean save(Ledger next){
  FileOutputStream out=null;
  try{
   byte[] b=v.seal(next);out=file.startWrite();out.write(b);file.finishWrite(out);out=null;
   if(!Arrays.equals(file.readFully(),b))throw new IOException("Write verification failed");
   next.plan.needsUpgrade=false;chat.resetTopic();return true;
  }
  catch(Exception ex){if(out!=null)file.failWrite(out);msg("Unable to save. Check free space.");return false;}
 }
 CancellationSignal activePrompt;
 void cancelBio(){
  CancellationSignal old=activePrompt;activePrompt=null;
  if(old!=null)old.cancel();
 }
 void promptBio(boolean setup){
  if(activePrompt!=null||setup!=(v!=null))return;
  CancellationSignal token=new CancellationSignal();activePrompt=token;
  final int generation=epoch;
  try{
   Bio.start(this,setup,token,new Bio.Result(){
    public void failed(String reason){
     if(activePrompt!=token)return;
     activePrompt=null;
     if(!reason.isEmpty())msg(reason);
    }
    public void authorized(javax.crypto.Cipher cipher,byte[] wrapped){
     if(activePrompt!=token||token.isCanceled()||generation!=epoch)return;
     activePrompt=null;
     if(setup){
      try{
       Bio.write(Main.this,v.wrap(cipher));
       reset();choose();msg("Biometric unlock is on.");
      }catch(Exception ex){msg("Couldn’t enable biometrics. Your password still works.");}
     }else{
      Vault unlocked=null;
      try{
       byte[] bytes=file.readFully();
       unlocked=Vault.unwrap(cipher,wrapped,bytes);
       Ledger records=unlocked.read(bytes);
       v=unlocked;l=records;
      }catch(Exception ex){
       if(unlocked!=null)unlocked.clear();
       msg("Use your password and set up biometrics again in Settings.");return;
      }
      if(l.plan.needsUpgrade&&!save()){lock();return;}
      reset();home();
     }
    }
   });
  }catch(Exception ex){
   cancelBio();msg(setup?"Check that your phone has a supported fingerprint or face enrolled.":"Use your password, then turn biometric unlock off and on in Settings.");
  }
 }
 void setupBio(){
  screen();back=this::choose;title("Biometric unlock");
  hint("Anyone with a supported biometric enrolled on this phone could open Pocket. Keep your app password for recovery.");
  confirmWithPassword("Continue",null,()->promptBio(true));
 }
 void confirmWithPassword(String caption,String phrase,Runnable onVerified){
  final EditText confirm;
  if(phrase!=null){
   hint("Type "+phrase+" to confirm. This cannot be undone.");
   confirm=input(phrase,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  }else confirm=null;
  EditText pw=passwordField("Confirm app password");
  TextView status=label(page,"",15,G);
  status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  btn(page,caption,true,()->{
   if(!pw.isEnabled()||activePrompt!=null)return;
   if(confirm!=null&&!phrase.equals(confirm.getText().toString().trim())){
    status.setText("Type "+phrase+" exactly to continue.");return;
   }
   if(pw.length()==0){status.setText("Enter your app password.");return;}
   char[] pass=new char[pw.length()];pw.getText().getChars(0,pass.length,pass,0);pw.setText("");
   if(confirm!=null)confirm.setEnabled(false);
   pw.setEnabled(false);status.setText("Checking password…");
   int generation=epoch;LinearLayout current=page;
   new Thread(()->{
    try{
     Vault trial=new Vault(pass,file.readFully());
     runOnUiThread(()->{
      boolean valid=generation==epoch&&page==current&&v!=null&&v.matches(trial);
      trial.clear();
      if(page!=current||generation!=epoch)return;
      if(confirm!=null)confirm.setEnabled(true);
      pw.setEnabled(true);status.setText(valid?"":"Check your password and try again.");
      if(valid)onVerified.run();
     });
    }catch(Exception e){runOnUiThread(()->{if(page==current){pw.setEnabled(true);if(confirm!=null)confirm.setEnabled(true);status.setText("Unable to verify your password.");}});}
    finally{Arrays.fill(pass,(char)0);}
   }).start();
  });
  if(phrase!=null){
   TextView danger=(TextView)page.getChildAt(page.getChildCount()-1);
   danger.setBackground(bg(0xffffb4ae));
  }
  btn(page,"Cancel",false,back);
 }
 void deletionOptions(){
  screen();back=this::choose;title("Delete account");
  hint("Choose a bank account or cash wallet to remove from Pocket. This cannot close a real bank account.");
  if(l.names.isEmpty())hint("No accounts are currently tracked.");
  for(int i=0;i<l.names.size();i++){
   int index=i;
   btn(page,account(i)+"   ·   "+money(l.balance(i)),false,()->reviewRemoval(index));
  }
  label(page,"Entire Pocket profile",20,0xffffb4ae);
  hint("This separate option erases all Pocket data on this phone.");
  btn(page,"Review full profile deletion",false,this::reviewProfileRemoval);
  btn(page,"Back to Settings",false,this::choose);
 }
 void reviewRemoval(int index){
  screen();back=this::deletionOptions;title("Delete this account?");
  label(page,account(index),22,W);
  int count=0,transfers=0;
  for(Ledger.Entry entry:l.entries){
   if(entry.type==Ledger.MOVE&&(entry.a==index||entry.b==index))transfers++;
   else if(entry.a==index&&entry.type!=Ledger.OPEN)count++;
  }
  hint("Balance removed   "+money(l.balance(index)));
  hint("Activity entries removed   "+count+"\nLinked transfers   "+transfers);
  hint("Other balances stay the same. Linked transfers keep the amount and date on the other side without the original note. Budget totals will update.");
  hint("Savings here become unassigned. Diary notes, goals, debts and your login stay. This clears the current chat.");
  if(l.names.size()==1)hint("This is your last tracked account. You can add another after deletion.");
  confirmWithPassword("Delete this account","DELETE",()->{
   try{
    Ledger next=l.withoutAccount(index);
    if(!save(next))return;
    l=next;id=Ledger.remap(id,index);chat.clear();home();msg("Account removed from Pocket.");
   }catch(Exception e){msg("Couldn’t remove this account. Check your records.");}
  });
 }
 void reviewProfileRemoval(){
  screen();back=this::deletionOptions;title("Erase all Pocket data?");
  hint("This permanently removes all tracked accounts, activity, debts, diary notes, savings, goals, budgets, app password, biometric access and settings from this phone.");
  hint("Pocket will close. Open it again for a fresh start. External screenshots and real bank accounts are unaffected.");
  confirmWithPassword("Erase all Pocket data","DELETE ALL",()->{
   try{
    if(getSystemService(ActivityManager.class).clearApplicationUserData()){
     clearSession();finishAndRemoveTask();return;
    }
   }catch(RuntimeException ignored){}
   msg("Android could not clear Pocket data.");
  });
 }
 int settingsOrigin;
 void choose(){
  screen();back=tabAction(settingsOrigin);
  SideMenu.header(this,4);
  hint(appVersion()+"   ·   "+l.names.size()+" accounts   ·   "+l.plan.diary.size()+" diary notes");
  label(page,"Biometric unlock",20,W);
  if(Build.VERSION.SDK_INT<28)hint("Available on supported phones running Android 9 or newer.");
  else if(Bio.enabled(this)){
   hint("On for this device. Your app password is still available.");
   btn(page,"Turn off biometric unlock",false,()->{
    try{Bio.disable(this);choose();msg("Biometric unlock is off.");}
    catch(Exception ex){msg("Couldn’t turn it off. Try again.");}
   });
  }else{
   hint("Use a supported fingerprint or face to unlock Pocket.");
   btn(page,"Enable biometric unlock",true,this::setupBio);
  }
  label(page,"Home layout",21,W);
  String[] opts={"A    Balance first","B    Account book","C    Monthly flow"};
  String[] info={"A lavender balance panel with quick actions.","Compare every account and tap one to filter.","See income and spending bars for this month."};
  for(int i=0;i<3;i++){int n=i;hint(info[i]);btn(page,opts[i],style==i,()->{style=n;getPreferences(0).edit().putInt("layout_v2",n).apply();home();});}
  label(page,"Session",20,W);
  hint("Logging out clears the chat and keeps your saved records on this phone.");
  btn(page,"Log out",false,this::lock);
  label(page,"Data management",20,W);
  btn(page,"Delete account",false,this::deletionOptions);
 }
 String money(long val){return hidden?"••••": "₹"+NumberFormat.getNumberInstance(new Locale("en","IN")).format(BigDecimal.valueOf(val,2));}
 String account(int n){return n<0?"All accounts":l.names.get(n);}
 void home(){
  screen();navigation(0);
  if(l.names.isEmpty()){title("Your first account");hint("Start with the balance you have now. Use a nickname instead of a bank account number.");btn(page,"+  Add account",true,()->form(0));return;}
  if(style==1){title("Accounts");for(int i=-1;i<l.names.size();i++){int n=i;btn(page,account(n)+"     "+money(l.balance(n)),id==n,()->{id=n;home();});}}
  else{
   hint(account(id));
   TextView amount=label(page,money(l.balance(id)),34,style==0?BG:W);
   if(style==0){amount.setBackground(bg(G));amount.setPadding(dp(18),dp(26),dp(12),dp(26));}
  }
  long inc=0,exp=0;String month=new SimpleDateFormat("MMMM yyyy",Locale.ENGLISH).format(new Date());
  for(Ledger.Entry e:l.entries)if((id<0||id==e.a)&&month.equals(new SimpleDateFormat("MMMM yyyy",Locale.ENGLISH).format(e.date))){if(e.type==Ledger.IN||e.type==Ledger.HOME)inc+=e.value;if(e.type==2)exp+=e.value;}
  hint(month);
  if(style==2){bar("Earned",inc,Math.max(inc,exp),G);bar("Spent",exp,Math.max(inc,exp),0xffffbe90);}
  else{LinearLayout r=row();label(r,"Income\n"+money(inc),16,G);label(r,"Expenses\n"+money(exp),16,W);}
  Plan.Snapshot s=new Plan.Snapshot(l,java.time.LocalDate.now());
  btn(page,"My week   ·   "+money(s.weeklySpendable())+" left to spend",false,this::myWeek);
  if(!hidden&&s.today.getDayOfWeek()==java.time.DayOfWeek.SUNDAY&&s.week.suggestion(s)>0)
   btn(page,"Review this week’s savings",true,this::myWeek);
  if(!hidden&&s.today.getDayOfWeek()==java.time.DayOfWeek.MONDAY&&new Plan.Week(l,s.today.minusWeeks(1)).suggestion(s)>0)
   btn(page,"Review last week’s savings",true,()->weekPage(true));
  long held=l.plan.reserved(id);
  if(held>0){
   hint("Set aside   "+money(held));
   if(held>l.balance(id))hint("Your savings exceed this balance. Review your allocations.");
  }
  if(s.planned()){
   label(page,(s.free<0?"Over budget by ":"Monthly budget left   ")+money(Math.abs(s.free)),15,s.free<0?0xffffbe90:G);
  }
  LinearLayout a=row();btn(a,"− Expense",true,()->form(2));btn(a,"+ Income",false,()->form(1));btn(a,"Transfer",false,()->form(3));
  label(page,"Activity",21,W);
  for(int i=l.entries.size()-1;i>=0;i--){
   Ledger.Entry e=l.entries.get(i);if(id>=0&&e.a!=id&&(e.type!=3||e.b!=id))continue;
   String sub=account(e.a)+(e.type==3?" → "+account(e.b):"");
   LinearLayout r=row();label(r,e.note,16,W);
   long d=e.delta(id);TextView val=label(r,(e.type==3&&id<0?"⇄ ":d<0?"−":d>0?"+":"")+money(e.value),16,d>0?G:W);val.setGravity(Gravity.END);
   label(page,sub+"   ·   "+new SimpleDateFormat("d MMM yyyy, HH:mm",Locale.ENGLISH).format(e.date),13,M);
   View line=put(page,new View(this));line.setMinimumHeight(dp(1));line.setBackgroundColor(C);
  }
 }
 void bar(String name,long value,long max,int color){
  label(page,name+"     "+money(value),17,color);ProgressBar p=put(page,new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal));
  p.setProgressTintList(android.content.res.ColorStateList.valueOf(color));p.setProgress(hidden||max==0?0:(int)(100.0*value/max),true);
 }
 void accounts(){
  screen();back=this::home;
  SideMenu.header(this,5);
  for(int i=-1;i<l.names.size();i++){
   int n=i;btn(page,account(n)+"     "+money(l.balance(n)),n==id,()->{id=n;home();});
  }
  btn(page,"+  Add account",false,()->form(0,this::accounts));
 }
 Spinner pick(String name,int n){hint(name);Spinner s=put(page,new Spinner(this));s.setMinimumHeight(dp(50));s.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,l.names));s.setSelection(n);return s;}
 void form(int type){form(type,this::home);}
 void form(int type,Runnable origin){
  if(type==3&&l.names.size()<2){msg("Add another account to transfer money.");return;}
  screen();back=origin;String what=new String[]{"New account","Income","Expense","Transfer"}[type];title(what);
  int n=Math.max(id,0);Spinner from=type==0?null:pick(type==3?"From":"Account",n),to=type==3?pick("To",(n+1)%l.names.size()):null;
  EditText note=input(type==0?"Account name":"Description (optional)",1),amount=input(type==0?"Opening balance (₹)":"Amount (₹)",8194);
  hint(type==0?"A zero opening balance is fine.":"This records an entry only. No money moves at your bank.");
  if(type==2&&!hidden){
   TextView check=label(page,"",15,G);
   btn(page,"Check budget before spending",false,()->{
    try{
     long price=Ledger.parse(amount.getText().toString().trim());
     long own=l.plan.available(l,from.getSelectedItemPosition());
     check.setText(Coach.check(new Plan.Snapshot(l,java.time.LocalDate.now()),price)+(own<price?" There isn’t enough unallocated money for this expense.":""));
    }catch(IllegalArgumentException ex){check.setText("Enter the amount first.");}
   });
   amount.addTextChangedListener(new TextWatcher(){
    public void beforeTextChanged(CharSequence x,int a,int b,int c){}
    public void onTextChanged(CharSequence x,int a,int b,int c){check.setText("");}
    public void afterTextChanged(Editable e){}
   });
   from.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
    public void onItemSelected(AdapterView<?> v,View view,int position,long key){check.setText("");}
    public void onNothingSelected(AdapterView<?> v){check.setText("");}
   });
  }
  btn(page,"Save",true,()->{
   try{
    String desc=note.getText().toString().trim();long val=Ledger.parse(amount.getText().toString().trim());
    if(type==0)l.open(desc,val);else l.add(type,from.getSelectedItemPosition(),to==null?-1:to.getSelectedItemPosition(),val,desc.isEmpty()?what:desc);
    if(!save()){l.entries.remove(l.entries.size()-1);if(type==0)l.names.remove(l.names.size()-1);return;}
    if(type==0)id=l.names.size()-1;else if(id>=0)id=from.getSelectedItemPosition();origin.run();
   }catch(IllegalArgumentException ex){msg(type==0?"Use a unique name (1–32 characters) and a valid balance.":"Check the accounts, description and positive amount (up to two decimals).");}
  });btn(page,"Cancel",false,origin);
 }
 Runnable tabAction(int tab){
  switch(tab){case 1:return this::people;case 2:return this::savings;case 3:return this::goals;case 4:return this::choose;case 5:return this::accounts;case 6:return this::myWeek;case 7:return this::diary;default:return this::home;}
 }
 void navigation(int tab){
  SideMenu.header(this,tab);
  addChatRing(tabAction(tab));
 }
 void myWeek(){weekPage(false);}
 void weekLine(String name,long value){
  LinearLayout line=row();
  label(line,name,16,M);label(line,money(value),17,W).setGravity(Gravity.END);
 }
 void weekPage(boolean previous){
  screen();back=previous?this::myWeek:this::home;navigation(6);
  Plan.Snapshot s=new Plan.Snapshot(l,java.time.LocalDate.now());
  Plan.Week w=previous?new Plan.Week(l,s.today.minusWeeks(1)):s.week;
  LinearLayout tabs=row();
  btn(tabs,"This week",!previous,this::myWeek);btn(tabs,"Last week",previous,()->weekPage(true));
  hint(w.dates()+"   ·   All accounts");
  if(!previous){
   LinearLayout cash=put(page,new LinearLayout(this));cash.setOrientation(1);
   cash.setBackground(bg(C));cash.setPadding(dp(16),dp(9),dp(16),dp(10));
   label(cash,"Free to spend this week",16,W);
   label(cash,money(s.weeklySpendable()),30,G);
   label(cash,hidden?"Weekly allocation plus earnings, less expenses.":Coach.weekMath(s),14,M);
  }
  weekLine("From balance",w.fromBalance);
  weekLine("Income",w.earned);
  if(w.legacyReceipt>0)hint("Income includes a previously recorded allowance of "+money(w.legacyReceipt)+". It counts toward this week’s base.");
  weekLine("Spent",w.spent);
  weekLine("Net saved",w.saved);
  if(!previous){
   weekLine("Outside this week",s.outsideWeek());
   hint("What stays in your accounts after this week’s spending money, savings, bills and debts.");
  }
  if(w.limit>0){
   long left=w.limit-w.spent;
   label(page,(left<0?"Over weekly limit by ":"Weekly limit left   ")+money(Math.abs(left)),17,left<0?0xffffbe90:G);
   hint("Spending limit   "+money(w.limit));
  }else hint("No weekly spending limit");
  if(!previous){
   if(l.names.isEmpty())btn(page,"Add account",true,()->form(0,this::myWeek));
   else{
    LinearLayout tools=row();
    btn(tools,"Add income",false,()->form(1,this::myWeek));btn(tools,"Add expense",false,()->form(2,this::myWeek));
   }
   btn(page,"Edit weekly plan",false,this::weekSettings);
  }
  label(page,"Weekly review",21,W);
  if(hidden){hint("Show balances to see your review.");return;}
  hint(Coach.review(w,s));
  if(l.plan.weeklyStart!=null&&w.start.isBefore(l.plan.weeklyStart))hint("Weekly savings tracking began "+l.plan.weeklyStart.format(Plan.DAY)+". Earlier savings still count toward your total.");
  if(w.skipped){
   btn(page,"Reopen review",false,()->skipWeek(w,false,previous));
  }else if(w.suggestion(s)>0){
   btn(page,"Choose where to save",true,()->reviewPot(w,previous));
   btn(page,"Skip this week",false,()->skipWeek(w,true,previous));
  }
  btn(page,"Ask about my spending",false,()->ask(previous?"Last week":"Weekly review",()->weekPage(previous)));
 }
 void skipWeek(Plan.Week w,boolean skip,boolean previous){
  if(skip)l.plan.skipped.add(w.start);else l.plan.skipped.remove(w.start);
  if(!save()){if(skip)l.plan.skipped.remove(w.start);else l.plan.skipped.add(w.start);return;}
  weekPage(previous);
 }
 void reviewPot(Plan.Week w,boolean previous){
  screen();back=()->weekPage(previous);title("Where to save?");
  hint("Choose a destination, then an account. You can change the amount before saving.");
  btn(page,"Piggy bank",true,()->moveGoal(l.plan.piggy,true,w));
  for(Plan.Goal g:l.plan.goals)if(g.remaining()>0)
   btn(page,g.name+"   ·   "+money(g.remaining())+" left",false,()->moveGoal(g,true,w));
  btn(page,"Cancel",false,back);
 }
 void weekSettings(){
  if(!revealPlan())return;
  screen();back=this::myWeek;title("Weekly plan");
  Plan.Week w=new Plan.Week(l,java.time.LocalDate.now());
  hint("Choose how much of your existing balance to use each week, starting this Monday. Enter zero to use earnings only. Spending reduces your account balance once.");
  EditText base=input("From existing balance (₹)",8194);base.setText(number(l.plan.allowanceFor(w.start)));
  hint("Optional spending limit for "+w.dates()+". Leave blank for no limit. Only expenses count toward it.");
  EditText cap=input("This week’s spending limit (₹)",8194);
  if(w.limit>0)cap.setText(number(w.limit));
  btn(page,"Save weekly plan",true,()->{
   try{
    if(!Plan.monday(java.time.LocalDate.now()).equals(w.start)){myWeek();msg("A new week has started.");return;}
    long value=Ledger.parse(base.getText().toString().trim());
    long limit=cap.length()==0?0:Ledger.parse(cap.getText().toString().trim());
    if(limit==0&&cap.length()>0)throw new IllegalArgumentException();
    Ledger next=Ledger.decode(l.encode());next.plan.allowances.put(w.start,value);
    if(limit==0)next.plan.limits.remove(w.start);else next.plan.limits.put(w.start,limit);
    if(save(next)){l=next;myWeek();}
   }catch(IllegalArgumentException ex){msg("Check the weekly amount. Use a positive limit or leave it blank.");}
   catch(IOException ex){msg("Couldn’t prepare this change.");}
  });
  btn(page,"Cancel",false,this::myWeek);
 }
 void diary(){
  screen();back=this::savings;navigation(7);
  if(hidden){
   hint("Your notes are hidden with your balances.");
   btn(page,"Show balances and diary",true,()->{hidden=false;diary();});return;
  }
  hint("Each amount belongs to one note. Tap a note to edit its amount without changing your budget.");
  btn(page,"+  New note",true,()->diaryEdit(-1));
  if(l.plan.diary.isEmpty()){
   label(page,"Your first entry",20,W);
   hint("For example, write where you keep your emergency money and what you’re saving it for.");
   return;
  }
  ArrayList<Integer> order=new ArrayList<>();
  for(int i=l.plan.diary.size()-1;i>=0;i--)order.add(i);
  order.sort((a,b)->l.plan.diary.get(b).date.compareTo(l.plan.diary.get(a).date));
  for(int index:order){
   Plan.DiaryEntry entry=l.plan.diary.get(index);
   LinearLayout card=put(page,new LinearLayout(this));card.setOrientation(1);
   card.setPadding(dp(14),dp(10),dp(14),dp(10));card.setBackground(SideMenu.ripple(this,C));
   label(card,entry.date.format(Plan.DAY),14,M);
   if(entry.amount!=null)label(card,money(entry.amount),21,G);
   if(!entry.title.isEmpty())label(card,entry.title,19,W);
   if(!entry.body.isEmpty()){
    TextView preview=label(card,entry.body,16,entry.title.isEmpty()?W:M);
    preview.setMaxLines(3);preview.setEllipsize(TextUtils.TruncateAt.END);
   }
   if(entry.amount==null){
    TextView add=label(card,"Add amount",15,G);
    add.setMinHeight(dp(48));add.setGravity(Gravity.CENTER_VERTICAL);add.setFocusable(true);
    add.setOnClickListener(v->diaryEdit(index));
   }
   card.setFocusable(true);card.setOnClickListener(v->diaryDetail(index));
  }
 }
 void diaryDetail(int index){
  Plan.DiaryEntry e=l.plan.diary.get(index);
  screen();back=this::diary;
  hint(e.date.format(Plan.DAY));title(e.title.isEmpty()?"Savings note":e.title);
  if(e.amount!=null)label(page,money(e.amount),23,G);
  if(!e.body.isEmpty()){
   TextView body=label(page,e.body,17,W);body.setLineSpacing(dp(4),1);
   body.setPadding(0,dp(8),0,dp(14));
  }
  btn(page,e.amount==null?"Edit note or add amount":"Edit note and amount",true,()->diaryEdit(index));
  btn(page,"Delete note",false,()->diaryDelete(index));
  btn(page,"Back to diary",false,this::diary);
 }
 void diaryDelete(int index){
  Plan.DiaryEntry e=l.plan.diary.get(index);
  screen();back=()->diaryDetail(index);title("Delete this note?");
  hint(e.date.format(Plan.DAY)+(e.title.isEmpty()?"":"   ·   "+e.title));
  if(e.title.isEmpty())label(page,e.body,16,W).setMaxLines(3);
  if(e.amount!=null)label(page,money(e.amount),19,G);
  hint("This permanently deletes the note.");
  btn(page,"Keep note",true,back);
  btn(page,"Delete permanently",false,()->{
   try{
    Ledger next=Ledger.decode(l.encode());next.plan.diary.remove(index);
    if(save(next)){l=next;diary();msg("Note deleted");}
   }catch(IOException ex){msg("Unable to delete the note. Try again.");}
  });
 }
 Dialog discardDialog;
 void confirmDiscard(Runnable leave){
  if(discardDialog!=null)return;
  AlertDialog dialog=new AlertDialog.Builder(this)
    .setTitle("Discard changes?").setMessage("Your unsaved writing will be lost.")
    .setNegativeButton("Keep writing",null).setPositiveButton("Discard",(d,which)->leave.run()).create();
  discardDialog=dialog;
  dialog.setOnDismissListener(d->{if(discardDialog==dialog)discardDialog=null;});
  dialog.show();
 }
 void diaryEdit(int index){
  Plan.DiaryEntry old=index<0?null:l.plan.diary.get(index);
  screen();title(old==null?"New note":"Edit note");
  Runnable leave=old==null?this::diary:()->diaryDetail(index);
  java.time.LocalDate initial=old==null?java.time.LocalDate.now():old.date;
  java.time.LocalDate[] date={initial};
  TextView pickDate=label(page,initial.format(Plan.DAY)+"   ·   Change date",16,W);
  pickDate.setBackground(bg(C));pickDate.setMinHeight(dp(50));pickDate.setGravity(Gravity.CENTER);pickDate.setFocusable(true);
  pickDate.setOnClickListener(v->{
   calendarDialog=new DatePickerDialog(this,(view,y,m,d)->{
    date[0]=java.time.LocalDate.of(y,m+1,d);pickDate.setText(date[0].format(Plan.DAY)+"   ·   Change date");
   },date[0].getYear(),date[0].getMonthValue()-1,date[0].getDayOfMonth());
   calendarDialog.getDatePicker().setMaxDate(System.currentTimeMillis());calendarDialog.show();
  });
  EditText name=input("Title (optional)",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
  label(page,"Amount for this note (₹)",16,G);
  EditText amount=input("Optional amount",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
  String originalAmount=old==null||old.amount==null?"":number(old.amount);
  amount.setText(originalAmount);
  hint("For this note only. Clear the field to remove the amount.");
  EditText body=input("Write your note here…",InputType.TYPE_CLASS_TEXT);
  body.setSingleLine(false);body.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
  body.setGravity(Gravity.TOP|Gravity.START);body.setMinLines(5);body.setHorizontallyScrolling(false);
  body.setLineSpacing(dp(3),1);
  TextWatcher writing=new TextWatcher(){
   public void beforeTextChanged(CharSequence a,int b,int c,int d){}
   public void onTextChanged(CharSequence a,int b,int c,int d){}
   public void afterTextChanged(Editable e){reset();}
  };
  for(EditText field:new EditText[]{name,amount,body}){
   field.addTextChangedListener(writing);
   field.setImeOptions(field.getImeOptions()|android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
   field.setSaveEnabled(false);
  }
  if(old!=null){name.setText(old.title);body.setText(old.body);}
  back=()->{
   boolean changed=!date[0].equals(initial)||!name.getText().toString().equals(old==null?"":old.title)
     ||!amount.getText().toString().equals(originalAmount)
     ||!body.getText().toString().equals(old==null?"":old.body);
   if(changed)confirmDiscard(leave);else leave.run();
  };
  btn(page,"Save note",true,()->{
   String heading=name.getText().toString().trim(),text=body.getText().toString().trim();
   if(heading.isEmpty()&&text.isEmpty()){msg("Write a title or a note first.");return;}
   if(heading.length()>80||text.length()>5000){msg("Use up to 80 characters for the title and 5,000 for the note.");return;}
   try{
    String raw=amount.getText().toString().trim();
    Long value=raw.isEmpty()?null:Ledger.parse(raw);
    Plan.DiaryEntry entry=new Plan.DiaryEntry(date[0],heading,text,value);
    Ledger next=Ledger.decode(l.encode());
    if(index<0)next.plan.diary.add(entry);else next.plan.diary.set(index,entry);
    if(save(next)){l=next;diary();msg("Note saved");}
   }catch(IllegalArgumentException ex){amount.setError("Use up to 11 digits and 2 decimal places or leave blank.");amount.requestFocus();}
   catch(IOException ex){msg("Unable to save the note. Try again.");}
  });
  btn(page,"Cancel",false,back);
 }
 void savings(){
  screen();back=this::home;navigation(2);
  Plan.Snapshot s=new Plan.Snapshot(l,java.time.LocalDate.now());
  Plan.Pot jar=l.plan.piggy;
  LinearLayout card=put(page,new LinearLayout(this));card.setOrientation(1);card.setBackground(bg(C));card.setPadding(dp(16),dp(12),dp(16),dp(12));
  LinearLayout head=put(card,new LinearLayout(this));head.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout totals=put(head,new LinearLayout(this));totals.setOrientation(1);
  label(totals,"Piggy bank",21,W);
  TextView saved=label(totals,money(jar.saved),30,G);
  saved.setAutoSizeTextTypeUniformWithConfiguration(16,30,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  saved.setMaxLines(2);saved.setMinHeight(dp(42));
  ImageView piggy=new ImageView(this);
  piggy.setImageResource(getResources().getIdentifier("piggy","drawable",getPackageName()));
  head.addView(piggy,new LinearLayout.LayoutParams(dp(76),dp(70)));
  label(card,"Total balance   "+money(l.balance(-1)),16,W);
  label(card,"After piggy bank and goals   "+money(l.plan.available(l,-1)),15,M);
  label(card,"Savings stay in your accounts. Your budget stays the same.",15,M);
  holdings(card,jar);
  LinearLayout actions=put(card,new LinearLayout(this));
  if(l.names.isEmpty())btn(actions,"Add account",true,()->form(0,this::savings));
  else btn(actions,"Add money",true,()->moveGoal(jar,true));
  if(jar.saved>0)btn(actions,"Release",false,()->moveGoal(jar,false));
  btn(page,"Savings diary",false,this::diary);
  label(page,s.month.format(Plan.MONTH)+"   ·   All accounts",21,W);
  hint("Income   "+money(s.earned)+"     Spent   "+money(s.spent));
  if(s.planned()){
   label(page,(s.free<0?"Over budget by ":"Budget left   ")+money(Math.abs(s.free)),19,s.free<0?0xffffbe90:G);
   hint((s.settings.limit==0?"Income-based budget   ":"Custom budget   ")+money(s.budget));
   if(s.bills>0)hint("Unpaid bills   "+money(s.bills));
   hint("Free to spend this week   "+money(s.weeklySpendable()));
  }else{
   hint("Record income to start this month’s budget or enter your own limit.");
   if(!l.names.isEmpty())btn(page,"Record income",false,()->form(1,this::savings));
  }
  label(page,"Net saved this month   "+money(s.added),17,W);
  hint("Piggy bank and goals combined, after releases.");
  LinearLayout tools=row();btn(tools,"Edit budget",false,this::budget);
  if(s.planned())btn(tools,"Show math",false,()->{if(revealPlan())ask("Show my math");});
  btn(page,"Goals   ·   "+money(l.plan.goalTotal())+" saved",false,this::goals);
  btn(page,"My week   ·   Review savings",false,this::myWeek);
  btn(page,"Monthly history",false,this::history);
 }
 void history(){
  screen();back=this::savings;title("Monthly history");
  hint("Net savings include money added to the piggy bank and goals, minus releases. Older versions kept only the latest month per goal.");
  java.time.YearMonth month=java.time.YearMonth.now();
  for(int i=0;i<12;i++){
   Plan.Snapshot s=new Plan.Snapshot(l,month.minusMonths(i).atDay(1));
   label(page,s.month.format(Plan.MONTH),19,W);
   hint("Income   "+money(s.earned)+"     Budget   "+money(s.budget));
   hint("Spent   "+money(s.spent)+"     Net saved   "+money(s.added));
  }
  btn(page,"Back to Savings",false,this::savings);
 }
 void holdings(LinearLayout card,Plan.Pot pot){
  for(Map.Entry<Integer,Long> f:pot.funds.entrySet())
   label(card,(f.getKey()<0?"Unassigned":account(f.getKey()))+"   ·   "+money(f.getValue()),15,M);
  if(pot.held(-1)>0)label(card,"To assign older savings, release them and add them back under an account.",14,M);
 }
 void goals(){
  screen();back=this::home;navigation(3);
  Plan.Snapshot s=new Plan.Snapshot(l,java.time.LocalDate.now());
  hint("Saved toward goals   "+money(l.plan.goalTotal()));
  btn(page,"+  New goal",true,()->goalForm(null));
  if(l.plan.goals.isEmpty())hint("Planning a date night? Give it a name, a target amount and a date. Tap Add money to set some aside in your account.");
  if(l.names.isEmpty())btn(page,"Add account",false,()->form(0,this::goals));
  for(Plan.Goal g:l.plan.goals){
   LinearLayout card=put(page,new LinearLayout(this));card.setOrientation(1);card.setBackground(bg(C));card.setPadding(dp(14),dp(10),dp(14),dp(10));
   label(card,g.name,21,W);
   label(card,"By "+g.deadline.format(Plan.DAY),14,M);
   label(card,money(g.saved)+" saved"+(hidden?"":"   ·   "+g.percent()+"%"),20,G);
   label(card,money(g.remaining())+" left of "+money(g.target),16,W);
   ProgressBar progress=put(card,new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal));
   progress.setProgressTintList(android.content.res.ColorStateList.valueOf(G));progress.setProgress(hidden?0:g.percent(),true);
   long need=g.needed(s.month);
   label(card,g.saved==g.target?"Target reached!":g.deadline.isBefore(s.today)?"Target date passed. Edit to choose a new date.":need==0?"On pace this month":"Aim for "+money(g.dailyNeed(s.today))+" a day "+(g.due.equals(s.month)?"until your date":"this month"),15,M);
   holdings(card,g);
   if(g.saved<g.target)btn(card,"Add money",true,()->moveGoal(g,true));
   LinearLayout actions=put(card,new LinearLayout(this));
   if(g.saved>0)btn(actions,"Release",false,()->moveGoal(g,false));
   btn(actions,"Edit",false,()->goalForm(g));
  }
 }
 boolean revealPlan(){
  if(!hidden)return true;
  msg("Tap Show before working with amounts.");return false;
 }
 String number(long n){return BigDecimal.valueOf(n,2).stripTrailingZeros().toPlainString();}
 void budget(){budget(this::savings);}
 void budget(Runnable origin){
  if(!revealPlan())return;
  screen();back=origin;title("Monthly budget");
  Plan.Snapshot s=new Plan.Snapshot(l,java.time.LocalDate.now());
  label(page,s.month.format(Plan.MONTH)+" income   "+money(s.earned),18,W);
  hint("Leave the limit blank to use your full recorded income. A custom limit applies only this month.");
  EditText total=input("Custom spending limit (₹)",8194);
  if(s.settings.limit>0)total.setText(number(s.settings.limit));
  btn(page,"Use income instead of a custom limit",false,()->total.setText(""));
  hint("Reserve unpaid bills for this month. Exclude debts in People.");
  EditText bills=input("Remaining bills (₹)",8194);
  if(s.bills>0)bills.setText(number(s.bills));
  TextView preview=label(page,"",16,G);
  TextWatcher watch=new TextWatcher(){
   public void beforeTextChanged(CharSequence x,int a,int b,int c){}
   public void onTextChanged(CharSequence x,int a,int b,int c){}
   public void afterTextChanged(Editable e){
    try{
     Plan.Budget b=readBudget(total,bills);
     long limit=b.spendingLimit(s.earned);
     preview.setText("Spending limit before bills   "+money(limit));
    }catch(IllegalArgumentException ex){preview.setText("Check the limit and bills.");}
   }
  };
  total.addTextChangedListener(watch);bills.addTextChangedListener(watch);
  watch.afterTextChanged(total.getText());
  btn(page,"Save budget",true,()->{
   try{
    if(!s.month.equals(java.time.YearMonth.now())){budget(origin);msg("New month. Review this month’s budget.");return;}
    Plan.Budget old=l.plan.months.put(s.month,readBudget(total,bills));
    if(!save()){if(old==null)l.plan.months.remove(s.month);else l.plan.months.put(s.month,old);return;}
    origin.run();
   }catch(IllegalArgumentException ex){msg("Enter a positive limit or leave it blank. Check the bills amount.");}
  });btn(page,"Cancel",false,origin);
 }
 Plan.Budget readBudget(EditText total,EditText bills){
  long limit=total.length()==0?0:Ledger.parse(total.getText().toString().trim());
  if(total.length()>0&&limit==0)throw new IllegalArgumentException();
  return new Plan.Budget(limit,bills.length()==0?0:Ledger.parse(bills.getText().toString().trim()));
 }
 DatePickerDialog calendarDialog;
 void goalForm(Plan.Goal g){
  if(!revealPlan())return;
  screen();back=this::goals;title(g==null?"New goal":"Edit goal");
  EditText name=input("Goal name, e.g. Date night",1),target=input("Target amount (₹)",8194);
  if(g!=null){name.setText(g.name);target.setText(number(g.target));}
  hint("Target date");
  java.time.LocalDate[] due={g==null?java.time.LocalDate.now().plusMonths(1):g.deadline};
  TextView pickDate=label(page,due[0].format(Plan.DAY)+"   ·   Change",17,W);
  pickDate.setBackground(bg(C));pickDate.setMinHeight(dp(54));pickDate.setGravity(Gravity.CENTER);pickDate.setFocusable(true);
  pickDate.setOnClickListener(a->{
   java.time.LocalDate today=java.time.LocalDate.now(),start=due[0].isBefore(today)?today:due[0];
   calendarDialog=new DatePickerDialog(this,(view,y,m,d)->{
    due[0]=java.time.LocalDate.of(y,m+1,d);pickDate.setText(due[0].format(Plan.DAY)+"   ·   Change");
   },start.getYear(),start.getMonthValue()-1,start.getDayOfMonth());
   calendarDialog.getDatePicker().setMinDate(today.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
   calendarDialog.show();
  });
  hint("Use Add money to set aside funds in an account. Pocket won’t move funds at your bank.");
  btn(page,g==null?"Create goal":"Save changes",true,()->{
   try{
    Plan.Goal next=new Plan.Goal(name.getText().toString(),Ledger.parse(target.getText().toString().trim()),due[0]);
    for(Plan.Goal other:l.plan.goals)if(other!=g&&other.name.equalsIgnoreCase(next.name)){msg("Choose a different goal name.");return;}
    if(g!=null&&next.target<g.saved){msg("The target must cover the amount already saved.");return;}
    if(g!=null){next.saved=g.saved;next.funds.putAll(g.funds);next.monthAdded=g.monthAdded;next.updated=g.updated;}
    int pos=g==null?l.plan.goals.size():l.plan.goals.indexOf(g);
    if(g==null)l.plan.goals.add(next);else l.plan.goals.set(pos,next);
    if(!save()){if(g==null)l.plan.goals.remove(pos);else l.plan.goals.set(pos,g);return;}
    goals();
   }catch(IllegalArgumentException e){msg("Enter a goal name up to 40 characters and a positive target.");}
  });
  if(g!=null&&g.saved==0)btn(page,"Remove empty goal",false,()->{
   int i=l.plan.goals.indexOf(g);l.plan.goals.remove(i);
   if(!save()){l.plan.goals.add(i,g);return;}goals();
  });
  btn(page,"Cancel",false,this::goals);
 }
 void moveGoal(Plan.Pot pot,boolean add){moveGoal(pot,add,null);}
 void moveGoal(Plan.Pot pot,boolean add,Plan.Week review){
  if(!revealPlan())return;
  Runnable origin=review!=null?()->weekPage(review.start.isBefore(Plan.monday(java.time.LocalDate.now()))):pot==l.plan.piggy?this::savings:this::goals;
  screen();back=origin;title(add?"Add money":"Release savings");
  hint(add?"Choose the account holding the money. Amounts shown are available after savings.":"Choose where to release the savings.");
  for(int i=add?0:-1;i<l.names.size();i++){
   int source=i;
   long available=add?l.plan.available(l,i):pot.held(i);
   if(!add&&available==0)continue;
   btn(page,(i<0?"Unassigned":account(i))+"   ·   "+money(available),false,()->{
    if(available==0){msg("No money available here. Choose another account or release savings.");return;}
    fundAmount(pot,add,source,origin,review);
   });
  }
  if(add&&l.names.isEmpty())btn(page,"Add account",true,()->form(0,origin));
  btn(page,"Cancel",false,origin);
 }
 void fundAmount(Plan.Pot pot,boolean add,int source,Runnable origin,Plan.Week review){
  screen();back=()->moveGoal(pot,add,review);
  Plan.Goal goal=pot instanceof Plan.Goal?(Plan.Goal)pot:null;
  title(goal==null?"Piggy bank":goal.name);
  Plan.Snapshot s=new Plan.Snapshot(l,java.time.LocalDate.now());
  long max=add?l.plan.canAdd(l,pot,source):pot.held(source);
  hint((source<0?"Unassigned":account(source))+(add?"   ·   Available to add":"   ·   Available to release"));
  label(page,money(max),28,G);
  if(source>=0)hint("Account balance   "+money(l.balance(source))+"\nAlready set aside   "+money(l.plan.reserved(source)));
  hint("Your bank balance and spending limits stay the same. Only the amount set aside changes.");
  EditText amount=input("Amount (₹)",8194);
  if(add&&max>s.cash-s.bills)hint("Up to "+money(Math.max(0,s.cash-s.bills))+" leaves room for your bills and debts.");
  if(review!=null){
   long suggested=Math.min(max,review.suggestion(s));
   if(suggested>0)amount.setText(number(suggested));
   hint("Edit the suggestion if you like. This deposit counts toward today’s savings and closes the review for "+review.dates()+".");
  }else if(!add||goal!=null){
   long suggested=add?Math.min(max,goal.needed(s.month)):max;
   if(suggested>0)btn(page,"Use "+money(suggested),false,()->amount.setText(number(suggested)));
  }
  btn(page,add?"Set aside":"Release savings",true,()->{
   try{
    long n=Ledger.parse(amount.getText().toString().trim());
    if(n<=0||n>max)throw new IllegalArgumentException();
    Ledger next=Ledger.decode(l.encode());
    Plan.Pot copy=goal==null?next.plan.piggy:next.plan.goals.get(l.plan.goals.indexOf(goal));
    next.plan.reserve(next,copy,source,add?n:-n,java.time.LocalDate.now());
    if(review!=null)next.plan.reviewed.add(review.start);
    if(!save(next))return;
    l=next;origin.run();
    msg(goal!=null&&copy.saved==goal.target?"Goal reached!":add?"Savings updated":"Savings released");
   }catch(IllegalArgumentException ex){msg("Enter a positive amount up to "+money(max)+".");}
   catch(IOException ex){msg("Unable to prepare this change. Try again.");}
  });
  btn(page,"Cancel",false,origin);
 }
 final class Ring extends View {
  final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
  final Matrix spin=new Matrix();
  final int[] colors={0xff89edff,0xff468cff,0xff875eff,0xffea90ff,0xffae96ff,0xff89edff};
  SweepGradient spectrum;
  Ring(){
   super(Main.this);setFocusable(true);
   setContentDescription("Open budget chat");setTooltipText("Budget chat");
   GradientDrawable disk=bg(0xff171c38);disk.setShape(GradientDrawable.OVAL);setBackground(disk);
   setElevation(dp(7));
  }
  protected void onSizeChanged(int w,int h,int oldW,int oldH){
   spectrum=new SweepGradient(w*.5f,h*.5f,colors,null);
  }
  protected void onDraw(Canvas c){
   super.onDraw(c);
   float x=getWidth()*.5f,y=getHeight()*.5f,u=Math.min(x,y);
   if(spectrum==null)return;
   boolean motion=android.animation.ValueAnimator.areAnimatorsEnabled();
   float angle=motion?(SystemClock.uptimeMillis()%6500)*360f/6500f:0;
   spin.setRotate(angle,x,y);spectrum.setLocalMatrix(spin);
   brush.setShader(spectrum);brush.setStyle(Paint.Style.STROKE);
   float radius=u*(isPressed()?.58f:.66f);
   for(int i=3;i>=0;i--){
    brush.setStrokeWidth(u*(.19f+i*.115f));brush.setAlpha(i==0?255:35/i);
    c.drawCircle(x,y,radius,brush);
   }
   if(motion&&isShown())postInvalidateDelayed(50);
  }
 }
 void addChatRing(Runnable origin){
  page.setPadding(page.getPaddingLeft(),page.getPaddingTop(),page.getPaddingRight(),dp(94));
  Ring ring=new Ring();
  FrameLayout.LayoutParams pin=new FrameLayout.LayoutParams(dp(58),dp(58),Gravity.BOTTOM|Gravity.END);
  pin.setMargins(dp(16),0,dp(18),dp(18));shell.addView(ring,pin);
  ring.setOnClickListener(a->ask("",origin));
 }
 void ask(String initial){ask(initial,this::savings);}
 void ask(String initial,Runnable origin){
  if(l==null)return;
  screen();back=origin;
  if(hidden){
   title("Budget chat");hint("Your balances are hidden. Show amounts to see your conversation.");
   btn(page,"Show amounts and open chat",true,()->{hidden=false;ask(initial,origin);});
   btn(page,"Back",false,origin);return;
  }
  shell.removeAllViews();
  Conversation view=new Conversation(origin);
  shell.addView(view,new FrameLayout.LayoutParams(-1,-1));
  if(!initial.isEmpty())view.send(initial);
 }
 final class Conversation extends LinearLayout {
  final LinearLayout thread=new LinearLayout(Main.this);
  final ScrollView messages=new ScrollView(Main.this);
  final LinearLayout prompts=new LinearLayout(Main.this);
  final EditText draft=new EditText(Main.this);
  final HorizontalScrollView strip=new HorizontalScrollView(Main.this);
  final Runnable origin;
  TextView action(String text,Runnable click){
   TextView t=new TextView(Main.this);t.setText(text);t.setTextSize(15);
   t.setTextColor(G);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setMinWidth(dp(48));
   t.setPadding(dp(12),0,dp(12),0);t.setFocusable(true);t.setOnClickListener(a->click.run());return t;
  }
  Conversation(Runnable from){
   super(Main.this);origin=from;setOrientation(VERTICAL);
   LinearLayout header=new LinearLayout(Main.this);header.setGravity(Gravity.CENTER_VERTICAL);
   TextView backBtn=action("‹",this::leave);backBtn.setTextSize(32);backBtn.setContentDescription("Back");
   header.addView(backBtn);
   TextView name=new TextView(Main.this);name.setText("Budget chat");name.setTextSize(21);name.setTextColor(W);
   name.setTypeface(Typeface.create("sans-serif-medium",0));header.addView(name,new LayoutParams(0,-2,1));
   header.addView(action("Clear",()->{chat.clear();ask("",origin);}));
   addView(header,new LayoutParams(-1,-2));
   TextView note=new TextView(Main.this);note.setText("Offline  ·  Chat clears when you lock");note.setTextSize(13);note.setTextColor(M);
   note.setPadding(dp(18),0,dp(12),dp(10));addView(note);
   thread.setOrientation(VERTICAL);thread.setPadding(dp(14),dp(6),dp(14),dp(6));messages.addView(thread);
   addView(messages,new LayoutParams(-1,0,1));
   if(chat.turns.isEmpty())bubble(chat.welcome(l,java.time.LocalDate.now()),false);
   for(String[] turn:chat.turns){bubble(turn[0],true);bubble(turn[1],false);}
   strip.setHorizontalScrollBarEnabled(false);strip.addView(prompts);
   prompts.setPadding(dp(10),0,dp(10),0);addView(strip,new LayoutParams(-1,-2));
   suggestions();
   LinearLayout composer=new LinearLayout(Main.this);composer.setGravity(Gravity.CENTER_VERTICAL);
   composer.setPadding(dp(12),dp(7),dp(12),dp(12));
   draft.setHint("Ask about your money…");draft.setHintTextColor(M);draft.setTextColor(W);draft.setTextSize(16);
   draft.setBackground(bg(C));draft.setPadding(dp(15),dp(12),dp(12),dp(12));draft.setMinHeight(dp(50));
   draft.setSingleLine(true);draft.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
   draft.setFilters(new InputFilter[]{new InputFilter.LengthFilter(250)});
   draft.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND|android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
   draft.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
   draft.setOnEditorActionListener((a,code,event)->{send(draft.getText().toString());return true;});
   composer.addView(draft,new LayoutParams(0,-2,1));
   TextView send=action("↑",()->send(draft.getText().toString()));send.setTextSize(24);send.setTextColor(BG);
   send.setContentDescription("Send message");send.setBackground(bg(G));
   LayoutParams arrow=new LayoutParams(dp(50),dp(50));arrow.leftMargin=dp(8);composer.addView(send,arrow);
   addView(composer,new LayoutParams(-1,-2));
   back=this::leave;
   messages.addOnLayoutChangeListener((a,x,y,r,b,ox,oy,oright,ob)->{if(b-y!=ob-oy)bottom();});
   bottom();
  }
  void leave(){
   ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(draft.getWindowToken(),0);
   origin.run();
  }
  void bottom(){messages.post(()->messages.scrollTo(0,Math.max(0,thread.getHeight()-messages.getHeight())));}
  void bubble(String text,boolean mine){
   TextView t=new TextView(Main.this);t.setText(text);t.setTextSize(16);t.setTextColor(mine?BG:W);
   t.setBackground(bg(mine?G:C));t.setPadding(dp(15),dp(11),dp(15),dp(11));t.setLineSpacing(dp(3),1);
   t.setMaxWidth(dp(Math.min(510,(int)(getResources().getConfiguration().screenWidthDp*.78f))));
   if(!mine)t.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
   LayoutParams lp=new LayoutParams(-2,-2);lp.gravity=mine?Gravity.END:Gravity.START;
   lp.setMargins(0,dp(5),0,dp(5));thread.addView(t,lp);
  }
  void chip(String text,Runnable click){
   TextView t=action(text,click);GradientDrawable shape=bg(0xff171e38);
   shape.setStroke(dp(1),0xff454b74);t.setBackground(shape);
   LayoutParams lp=new LayoutParams(-2,-2);lp.setMargins(dp(4),0,dp(4),0);prompts.addView(t,lp);
  }
  void suggest(String text){chip(text,()->send(text));}
  void suggestions(){
   prompts.removeAllViews();strip.scrollTo(0,0);
   if(l.names.isEmpty())chip("Add account",()->form(0,()->ask("",origin)));
   boolean planned=new Plan.Snapshot(l,java.time.LocalDate.now()).planned();
   if(!planned)chip("Set budget",()->budget(()->ask("",origin)));
   if(chat.proposal>0){
    suggest("What about half?");suggest("Why?");suggest("What if I skip it?");
   }else if(planned&&!l.names.isEmpty()){
    suggest("Suggest my next step");suggest("Daily limit");suggest("Savings goals");
   }
   suggest("Weekly review");suggest("Free to spend");suggest("Piggy bank");suggest("Where did I spend?");suggest("Who owes me?");
  }
  void send(String value){
   if(l==null||!isAttachedToWindow()&&getParent()==null||value.trim().isEmpty())return;
   String q=value.trim();String reply=chat.send(l,java.time.LocalDate.now(),q);
   if(draft.getText().toString().trim().equals(q))draft.setText("");
   bubble(q,true);bubble(reply,false);
   while(thread.getChildCount()>61)thread.removeViewAt(0);
   View latest=thread.getChildAt(thread.getChildCount()-1);
   latest.setAlpha(.4f);latest.setTranslationY(dp(5));latest.animate().alpha(1).translationY(0).setDuration(160).start();
   suggestions();
   messages.post(()->messages.scrollTo(0,Math.max(0,Math.min(latest.getTop()-dp(6),thread.getHeight()-messages.getHeight()))));
  }
 }
 void people(){
  screen();back=this::home;
  navigation(1);
  LinearLayout totals=row();
  label(totals,"Owed to me\n"+money(l.outstanding(true)),18,G);
  label(totals,"I owe\n"+money(l.outstanding(false)),18,0xffffbe90);
  hint("These amounts are separate from your bank balances.");
  btn(page,"+  Add debt",true,this::newDebt);
  LinearLayout filters=row();
  btn(filters,"Outstanding",!showClosed,()->{showClosed=false;people();});
  btn(filters,"Settled",showClosed,()->{showClosed=true;people();});
  int count=0;
  for(int i=l.debts.size()-1;i>=0;i--){
   Ledger.Debt debt=l.debts.get(i);
   if((debt.remaining()==0)!=showClosed)continue;
   count++;
   LinearLayout card=put(page,new LinearLayout(this));card.setOrientation(1);
   card.setPadding(dp(14),dp(10),dp(14),dp(10));card.setBackground(bg(C));
   label(card,debt.person,20,W);
   String direction=debt.owedToMe?"Owed to me":"I owe";
   label(card,direction+"   ·   "+money(showClosed?debt.amount:debt.remaining()),17,debt.owedToMe?G:0xffffbe90);
   String created=new SimpleDateFormat("d MMM yyyy",Locale.ENGLISH).format(new Date(debt.created));
   label(card,created+(debt.note.isEmpty()?"":"   ·   "+debt.note),14,M);
   if(debt.paid>0)label(card,"Paid "+money(debt.paid)+" of "+money(debt.amount),14,W);
   if(!showClosed)btn(card,debt.owedToMe?"Record money received":"Record repayment",true,()->payment(debt));
   if(count<=5){card.setTranslationY(dp(10));card.animate().translationY(0).setStartDelay(count*28).setDuration(180).start();}
  }
  if(count==0)hint(showClosed?"Fully paid debts will appear here.":"No outstanding debts.");
 }
 void newDebt(){
  screen();back=this::people;title("Add debt");
  RadioGroup group=put(page,new RadioGroup(this));group.setOrientation(0);
  RadioButton receive=new RadioButton(this),owe=new RadioButton(this);
  receive.setId(View.generateViewId());owe.setId(View.generateViewId());
  receive.setText("They owe me");owe.setText("I owe them");
  for(RadioButton item:new RadioButton[]{receive,owe}){
   item.setTextColor(W);item.setMinHeight(dp(54));group.addView(item,new RadioGroup.LayoutParams(0,-2,1));
  }
  group.check(receive.getId());
  EditText person=input("Person’s name",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
  EditText amount=input("Amount (₹)",8194),note=input("What for? (optional)",1);
  hint("This only updates People. Record any bank movement separately.");
  btn(page,"Save debt",true,()->{
   try{
    Ledger.Debt debt=new Ledger.Debt(person.getText().toString(),note.getText().toString(),receive.isChecked(),Ledger.parse(amount.getText().toString().trim()),System.currentTimeMillis());
    l.debts.add(debt);
    if(!save()){l.debts.remove(debt);return;}
    showClosed=false;people();
   }catch(IllegalArgumentException ex){msg("Enter a name (1–48 characters), a positive amount and a note up to 100 characters.");}
  });
  btn(page,"Cancel",false,this::people);
 }
 void payment(Ledger.Debt debt){
  screen();back=this::people;title(debt.person);
  hint(debt.owedToMe?"They owe you":"You owe them");
  label(page,money(debt.remaining()),30,G);
  EditText amount=input(debt.owedToMe?"Amount received (₹)":"Amount paid (₹)",8194);
  hint("Enter a partial or full payment. Bank balances stay unchanged.");
  btn(page,"Fill remaining amount",false,()->{
   amount.setText(BigDecimal.valueOf(debt.remaining(),2).toPlainString());amount.setSelection(amount.length());
  });
  btn(page,"Save payment",true,()->{
   try{
    long previous=debt.paid;debt.pay(Ledger.parse(amount.getText().toString().trim()));
    if(!save()){debt.paid=previous;return;}
    showClosed=debt.remaining()==0;people();msg(showClosed?"Debt settled":"Payment saved");
   }catch(IllegalArgumentException ex){msg("Enter a positive amount up to the remaining balance.");}
  });
  btn(page,"Cancel",false,this::people);
 }
 private static final class ModernBack{
  static void install(Main activity){
   activity.setRecentsScreenshotEnabled(false);
   activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,activity::handleBack);
  }
 }
 final BackGuard exitGuard=new BackGuard();
 Dialog exitDialog;
 Toast exitHint;
 void resetExit(){
  exitGuard.reset();
  if(exitHint!=null){exitHint.cancel();exitHint=null;}
  if(exitDialog!=null){exitDialog.dismiss();exitDialog=null;}
 }
 void confirmExit(){
  resetExit();
  Dialog dialog=new Dialog(this);
  exitDialog=dialog;
  dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  ScrollView wrap=new ScrollView(this);
  LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);
  panel.setGravity(Gravity.CENTER_HORIZONTAL);panel.setPadding(dp(18),dp(14),dp(18),dp(16));
  wrap.setBackground(bg(C));wrap.addView(panel);
  ImageView money=new ImageView(this);
  money.setImageResource(getResources().getIdentifier("crying_money","drawable",getPackageName()));
  panel.addView(money,new LinearLayout.LayoutParams(dp(108),dp(80)));
  label(panel,"You wanna quit?",22,W).setGravity(Gravity.CENTER);
  TextView note=label(panel,"Your money will miss you.",15,M);
  note.setGravity(Gravity.CENTER);note.setPadding(0,0,0,dp(10));
  LinearLayout actions=put(panel,new LinearLayout(this));
  btn(actions,"Quit",false,()->{
   if(exitDialog!=dialog)return;
   clearSession();if(!moveTaskToBack(true))finish();
  });
  btn(actions,"Stay",true,dialog::dismiss);
  dialog.setContentView(wrap);dialog.setCanceledOnTouchOutside(true);
  dialog.setOnDismissListener(d->{if(exitDialog==dialog)exitDialog=null;});
  Window window=dialog.getWindow();window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
  window.setDimAmount(.68f);dialog.show();
  window.setLayout(Math.min(dp(310),getResources().getDisplayMetrics().widthPixels-dp(32)),WindowManager.LayoutParams.WRAP_CONTENT);
  money.setRotation(-7);money.animate().rotation(0).setDuration(380).start();
 }
 void handleBack(){
  if(isFinishing()||returning)return;
  if(drawer!=null){drawer.dismiss();return;}
  if(exitDialog!=null){resetExit();return;}
  if(back!=null){back.run();return;}
  if(passwordPage){lock();return;}
  if(exitGuard.confirm(SystemClock.elapsedRealtime())){confirmExit();return;}
  if(exitHint!=null)exitHint.cancel();
  exitHint=Toast.makeText(this,"Press Back again to quit",Toast.LENGTH_SHORT);exitHint.show();
 }
 @Override public void onBackPressed(){handleBack();}
}
