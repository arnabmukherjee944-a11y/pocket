package in.pocket.local;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Build;
import android.view.*;
import android.widget.*;
import android.text.TextUtils;
import android.view.animation.DecelerateInterpolator;
import static in.pocket.local.Main.*;

// One activity-owned overlay. Never retain the ledger or the previous activity.
final class SideMenu extends FrameLayout {
 static final String[] TITLES={"Home","People","Savings","Goals","Settings","Switch account","My week","Savings diary"};
 static final String[] ICONS={"home","people","savings","goals"};
 final Main host;
 final int selected;
 final FrameLayout root;
 final View shade;
 final LinearLayout panel;
 final View trigger;
 final int widthPx;
 final int slop;
 boolean closing,swiping;
 float downX,downY;
 int dp(int n){return host.dp(n);}
 static ImageView icon(Main a,String name,int color){
  ImageView image=new ImageView(a);
  image.setImageResource(a.getResources().getIdentifier("nav_"+name,"drawable",a.getPackageName()));
  image.setColorFilter(color);image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
  return image;
 }
 static RippleDrawable ripple(Main a,int fill){
  return new RippleDrawable(ColorStateList.valueOf(0x448977ef),a.bg(fill),a.bg(Color.WHITE));
 }
 static ImageView control(Main a,String name,String text,Runnable action){
  ImageView button=icon(a,name,W);
  button.setContentDescription(text);button.setTooltipText(text);button.setFocusable(true);
  button.setBackground(ripple(a,Color.TRANSPARENT));button.setOnClickListener(v->action.run());
  return button;
 }
 static void header(Main a,int selected){
  LinearLayout bar=new LinearLayout(a);
  bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(a.dp(8),0,a.dp(16),0);
  bar.setBackgroundColor(BG);
  ImageView menu=control(a,"menu","Open navigation",()->{});
  menu.setOnClickListener(v->{
   if(a.drawer!=null||a.l==null)return;
   a.resetExit();
   a.drawer=new SideMenu(a,selected,v);a.drawer.open();
  });
  bar.addView(menu,a.dp(48),a.dp(48));
  TextView title=new TextView(a);title.setText(TITLES[selected]);title.setTextSize(21);
  title.setTextColor(W);title.setTypeface(Typeface.create("sans-serif-medium",0));
  title.setPadding(a.dp(6),a.dp(8),0,a.dp(8));
  bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  View content=a.shell.getChildAt(0);
  a.shell.removeView(content);
  LinearLayout stack=new LinearLayout(a);stack.setOrientation(LinearLayout.VERTICAL);
  bar.setMinimumHeight(a.dp(56));stack.addView(bar,-1,-2);
  stack.addView(content,new LinearLayout.LayoutParams(-1,0,1));
  a.shell.addView(stack,new FrameLayout.LayoutParams(-1,-1));
  a.page.setPadding(a.dp(20),a.dp(6),a.dp(20),a.dp(32));
 }
 SideMenu(Main a,int tab,View opener){
  super(a);host=a;selected=tab;root=a.shell;trigger=opener;
  slop=ViewConfiguration.get(a).getScaledTouchSlop();
  widthPx=Math.min(dp(328),Math.round(.86f*(root.getWidth()-root.getPaddingLeft()-root.getPaddingRight())));
  setClickable(true);setTranslationZ(dp(16));setElevation(dp(1));
  if(Build.VERSION.SDK_INT>=28)setAccessibilityPaneTitle("Pocket navigation");
  shade=new View(a);shade.setBackgroundColor(0x99040715);shade.setOnClickListener(v->dismiss());
  addView(shade,new LayoutParams(-1,-1));
  panel=new LinearLayout(a);panel.setOrientation(LinearLayout.VERTICAL);panel.setClickable(true);
  panel.setBackgroundColor(0xff171c34);panel.setPadding(dp(12),dp(6),dp(12),dp(12));
  addView(panel,new LayoutParams(widthPx,-1,Gravity.LEFT));
  LinearLayout brand=new LinearLayout(a);brand.setGravity(Gravity.CENTER_VERTICAL);
  brand.setPadding(dp(10),0,0,0);
  ImageView logo=new ImageView(a);logo.setImageResource(a.getApplicationInfo().icon);
  logo.setClipToOutline(true);logo.setBackground(a.bg(BG));brand.addView(logo,dp(34),dp(34));
  TextView name=a.label(brand,"Pocket",21,W);name.setPadding(dp(8),0,0,0);
  ImageView close=control(a,"close","Close navigation",this::dismiss);
  brand.addView(close,dp(48),dp(48));panel.addView(brand,-1,-2);
  ScrollView scroll=new ScrollView(a);scroll.setVerticalScrollBarEnabled(false);
  LinearLayout list=new LinearLayout(a);list.setOrientation(LinearLayout.VERTICAL);
  list.setPadding(0,dp(12),0,dp(10));scroll.addView(list);
  panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  item(list,ICONS[0],TITLES[0],tab==0,a::home);
  item(list,"week",TITLES[6],tab==6,a::myWeek);
  for(int i=1;i<4;i++)item(list,ICONS[i],TITLES[i],i==tab,a.tabAction(i));
  item(list,"diary",TITLES[7],tab==7,a::diary);
  item(list,"chat","Budget chat",false,()->a.ask("",a.tabAction(tab)));
  divider(list);
  TextView label=a.label(list,"Accounts",14,M);label.setPadding(dp(12),dp(5),0,dp(3));
  item(list,"accounts","Switch account",tab==5,a::accounts);
  item(list,"add","Add account",false,()->a.form(0,a.tabAction(tab)));
  if(!a.l.names.isEmpty()){
   for(int i=-1;i<a.l.names.size();i++){
    final int n=i;
    item(list,null,a.account(n),i==a.id,()->{a.id=n;a.home();});
   }
  }
  LinearLayout footer=a.getResources().getConfiguration().screenHeightDp<430?list:panel;
  divider(footer);
  item(footer,a.hidden?"show":"hide",a.hidden?"Show balances":"Hide balances",false,()->{
   a.hidden=!a.hidden;a.tabAction(tab).run();
  });
  item(footer,"settings","Settings",tab==4,()->{a.settingsOrigin=tab;a.choose();});
 }
 void divider(LinearLayout parent){
  View rule=new View(host);rule.setBackgroundColor(0xff333a58);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));
  lp.setMargins(dp(10),dp(10),dp(10),dp(8));parent.addView(rule,lp);
 }
 void item(LinearLayout parent,String glyph,String title,boolean active,Runnable go){
  LinearLayout line=new LinearLayout(host);line.setGravity(Gravity.CENTER_VERTICAL);
  line.setMinimumHeight(dp(50));line.setPadding(dp(14),dp(5),dp(10),dp(5));
  line.setBackground(ripple(host,active&&glyph!=null?0xff332f59:Color.TRANSPARENT));
  line.setFocusable(true);line.setSelected(active);line.setContentDescription(title);
  int ink=active?G:W;
  if(glyph!=null)line.addView(icon(host,glyph,ink),dp(22),dp(22));
  else{
   TextView letter=new TextView(host);letter.setTextColor(ink);letter.setTextSize(13);
   letter.setText(title.substring(0,title.offsetByCodePoints(0,1)).toUpperCase(java.util.Locale.getDefault()));
   letter.setGravity(Gravity.CENTER);letter.setBackground(host.bg(C));
   line.addView(letter,dp(26),dp(26));
  }
  TextView t=host.label(line,title,glyph==null?15:16,ink);
  t.setPadding(dp(10),0,dp(4),0);t.setMaxLines(2);t.setEllipsize(TextUtils.TruncateAt.END);
  if(active&&glyph==null)line.addView(icon(host,"check",G),dp(18),dp(18));
  line.setOnClickListener(v->{
   if(closing||host.drawer!=this||host.l==null)return;
   if(active&&glyph!=null){dismiss();return;}
   detach();go.run();
  });
  parent.addView(line,-1,-2);
 }
 void open(){
  for(int i=0;i<root.getChildCount();i++)root.getChildAt(i).setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  root.addView(this,new LayoutParams(-1,-1));
  panel.setTranslationX(-widthPx);shade.setAlpha(0);slide(false);
  panel.getChildAt(0).requestFocus();
 }
 void slide(boolean hide){
  panel.animate().cancel();shade.animate().cancel();
  closing=hide;shade.animate().alpha(hide?0f:1f).setDuration(180).start();
  panel.animate().translationX(hide?-widthPx:0).setDuration(hide?185:235)
   .setInterpolator(new DecelerateInterpolator()).withEndAction(hide?this::detach:null).start();
 }
 void dismiss(){if(!closing)slide(true);}
 void detach(){
  closing=true;panel.animate().cancel();shade.animate().cancel();
  if(host.drawer!=this)return;
  host.drawer=null;root.removeView(this);
  for(int i=0;i<root.getChildCount();i++)root.getChildAt(i).setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
  if(!isInTouchMode())trigger.requestFocus();
 }
 @Override public boolean onInterceptTouchEvent(MotionEvent e){
  if(closing)return true;
  if(e.getActionMasked()==MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();swiping=false;}
  if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&downX<widthPx){
   float dx=downX-e.getX();
   if(dx>slop&&dx>Math.abs(e.getY()-downY)*1.5f){
    swiping=true;panel.animate().cancel();shade.animate().cancel();return true;
   }
  }
  return false;
 }
 @Override public boolean onTouchEvent(MotionEvent e){
  if(!swiping||closing)return true;
  float distance=Math.min(widthPx,Math.max(0,downX-e.getX()));
  if(e.getActionMasked()==MotionEvent.ACTION_MOVE){
   panel.setTranslationX(-distance);shade.setAlpha(1f-distance/widthPx);
  }else if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL){
   swiping=false;slide(e.getActionMasked()==MotionEvent.ACTION_UP&&distance>widthPx*.22f);
  }
  return true;
 }
}
