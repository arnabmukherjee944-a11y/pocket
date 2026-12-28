package in.pocket.local;

final class BackGuard {
 private long first=-1;
 boolean confirm(long now){
  boolean twice=first>=0 && now>=first && now-first<=2000;
  first=twice?-1:now;
  return twice;
 }
 void reset(){first=-1;}
}
