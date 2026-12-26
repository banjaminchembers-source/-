package ru.dimon.pet;
import android.graphics.*;
import android.os.*;
import android.service.wallpaper.WallpaperService;
import android.view.*;
import android.view.SurfaceHolder;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class PetWallpaper extends WallpaperService {
 @Override public Engine onCreateEngine(){ return new Pet(); }
 class Pet extends Engine {
  final Handler handler=new Handler(Looper.getMainLooper());
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  final Random random=new Random();
  final Map<String,Bitmap> cache=new HashMap<>();
  final List<String[]> idle=new ArrayList<>(), taps=new ArrayList<>(), idleDeck=new ArrayList<>(), tapDeck=new ArrayList<>();
  boolean visible, answerTap, mirror;
  String pose="hello", phrase="Привет!";
  long started, until;
  final Runnable ticker=new Runnable(){ public void run(){ if(!visible)return; if(SystemClock.uptimeMillis()>=until)nextAction(); draw(); handler.postDelayed(this,33); }};
  Pet(){ setTouchEventsEnabled(true); readPhrases(); act("hello","Привет!",2800); }
  void readPhrases(){
   try(BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open("phrases.txt"),StandardCharsets.UTF_8))){
    for(String s;(s=r.readLine())!=null;){String[] x=s.trim().split("\\|",2);if(x.length<2)continue;if(x[0].startsWith("!")){x[0]=x[0].substring(1);taps.add(x);}else idle.add(x);}
   }catch(Exception ignored){} Collections.shuffle(idle);Collections.shuffle(taps);
  }
  String file(String k){
   switch(k){
    case "hello":case "stand":case "sing":return "01-privet.webp";
    case "think":return "02-dumaet.webp"; case "laugh":return "03-smeetsya.webp";
    case "angry":return "04-zlitsya.webp"; case "yawn":case "cough":return "05-sonny.webp";
    case "dance":case "skate":return "06-tantsuet.webp"; case "look":return "07-smotri.webp";
    case "super":case "guitar":return "08-super.webp"; case "shrug":return "09-ne-znayu.webp";
    case "read":return "10-chitaet.webp"; case "laptop":return "laptop.webp";
    case "wipe":return "wipe.webp"; case "beer":return "beer.webp";
    case "wow":case "surprise":return "wow.webp"; case "chair":return "stand.webp";
    default:return "01-privet.webp";
   }
  }
  Bitmap image(String k){
   if(cache.containsKey(k))return cache.get(k);
   Bitmap b=null;try(InputStream in=getAssets().open(file(k))){b=BitmapFactory.decodeStream(in);}catch(Exception ignored){}
   cache.put(k,b);return b;
  }
  void act(String a,String t,int ms){pose=a;phrase=t;started=SystemClock.uptimeMillis();until=started+ms;mirror=false;}
  void say(List<String[]> deck,List<String[]> all){
   if(all.isEmpty()){act("stand",null,2600);return;}
   if(deck.isEmpty()){deck.addAll(all);Collections.shuffle(deck);}
   String[] x=deck.remove(0);act(x[0],x[1],Math.min(6500,2600+x[1].length()*55));
  }
  void nextAction(){
   if(!pose.equals("stand")&&!pose.equals("hello")){act("stand",null,2000+random.nextInt(1800));return;}
   if(answerTap){answerTap=false;say(tapDeck,taps);return;}
   int n=random.nextInt(10);if(n==0)act("yawn","Кхе-кхе!",2100);else if(n==1)act("wipe",null,3500);else if(n==2)act("dance",null,4200);else say(idleDeck,idle);
  }
  @Override public void onTouchEvent(MotionEvent e){if(e.getAction()!=MotionEvent.ACTION_DOWN)return;int w=getSurfaceHolder().getSurfaceFrame().width();act("look","Чё там ёпт...?",1700);answerTap=true;mirror=e.getX()<w/2f;}
  @Override public void onVisibilityChanged(boolean v){visible=v;if(v){handler.removeCallbacks(ticker);handler.post(ticker);}else handler.removeCallbacks(ticker);}
  @Override public void onSurfaceChanged(SurfaceHolder h,int f,int w,int he){super.onSurfaceChanged(h,f,w,he);draw();}
  @Override public void onSurfaceDestroyed(SurfaceHolder h){visible=false;handler.removeCallbacks(ticker);super.onSurfaceDestroyed(h);}
  void draw(){
   SurfaceHolder h=getSurfaceHolder();Canvas c=null;
   try{c=h.lockCanvas();if(c==null)return;int w=c.getWidth(),he=c.getHeight();
    c.drawColor(Color.rgb(13,16,24));p.setShader(new LinearGradient(0,0,0,he,Color.rgb(24,29,43),Color.rgb(7,9,15),Shader.TileMode.CLAMP));c.drawRect(0,0,w,he,p);p.setShader(null);
    Bitmap b=image(pose);if(b==null)b=image("stand");if(b==null){drawFallback(c,w,he);return;}
    float t=(SystemClock.uptimeMillis()-started)/1000f,hh=he*.47f,ww=hh*b.getWidth()/(float)b.getHeight(),max=w*.88f;
    if(ww>max){hh*=max/ww;ww=max;}float x=w/2f,floor=he*.91f,sx=mirror?-1:1,sy=1+.008f*(float)Math.sin(t*2.4),angle=0;
    if(pose.equals("dance")||pose.equals("skate")){angle=5*(float)Math.sin(t*8);floor-=he*.018f*Math.abs((float)Math.sin(t*8));if(((int)(t*1.5)&1)==1)sx=-sx;}
    else if(pose.equals("wipe"))x+=w*.1f*(float)Math.sin(t*3);
    else if(pose.equals("cough"))x+=w*.008f*(float)Math.sin(t*25);
    c.save();c.translate(x,floor);c.rotate(angle);c.scale(sx,sy);c.drawBitmap(b,null,new RectF(-ww/2,-hh,ww/2,0),p);c.restore();
    if(phrase!=null&&!phrase.trim().isEmpty())bubble(c,w,Math.max(he*.08f,floor-hh));
   }catch(Exception ignored){}finally{if(c!=null)h.unlockCanvasAndPost(c);}
  }
  void drawFallback(Canvas c,int w,int h){
   p.setShader(null);p.setColor(Color.WHITE);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(w*.09f);c.drawText("Димон",w/2f,h*.52f,p);p.setTextSize(w*.04f);c.drawText("Файлы персонажа загружаются",w/2f,h*.57f,p);p.setTextAlign(Paint.Align.LEFT);
  }
  void bubble(Canvas c,int w,float topOfCharacter){
   float size=Math.max(24,w*.045f),max=w*.78f;p.setTypeface(Typeface.create("sans-serif-medium",0));p.setTextSize(size);p.setColor(Color.BLACK);
   List<String> lines=new ArrayList<>();String line="";
   for(String word:phrase.split(" ")){String n=line.isEmpty()?word:line+" "+word;if(!line.isEmpty()&&p.measureText(n)>max){lines.add(line);line=word;}else line=n;}if(!line.isEmpty())lines.add(line);
   float lh=size*1.24f,wide=0;for(String s:lines)wide=Math.max(wide,p.measureText(s));
   float px=w*.035f,py=size*.48f,bw=Math.min(w*.88f,wide+px*2),bh=lines.size()*lh+py*2,left=(w-bw)/2,top=Math.max(8,topOfCharacter-bh-size*.8f);
   p.setColor(Color.rgb(255,246,235));c.drawRoundRect(left,top,left+bw,top+bh,size*.42f,size*.42f,p);
   Path tail=new Path();tail.moveTo(w*.53f,top+bh-2);tail.lineTo(w*.57f,top+bh+size*.48f);tail.lineTo(w*.61f,top+bh-2);tail.close();c.drawPath(tail,p);
   p.setColor(Color.rgb(25,22,22));p.setTextAlign(Paint.Align.CENTER);for(int i=0;i<lines.size();i++)c.drawText(lines.get(i),w/2f,top+py+size+i*lh,p);p.setTextAlign(Paint.Align.LEFT);
  }
 }
}