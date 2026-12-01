#include "../app/src/main/cpp/modules.hpp"
#include <cassert>
int main() {
    Scene s;
    Fullbright light;
    s.ambient=.3f;
    light.setEnabled(true,s);
    light.setEnabled(true,s);
    assert(s.ambient==1);
    light.setEnabled(false,s);
    assert(s.ambient==.3f);
    XRay x;
    x.setEnabled(true,s); assert(s.reveal);
    x.setEnabled(false,s); assert(!s.reveal);
    MobRadar radar;
    radar.setEnabled(true,s); radar.onTick(s,0); assert(s.highlighted==0);
    radar.radius=2; radar.onTick(s,0); assert(s.highlighted==-1);
    radar.radius=3; radar.onTick(s,0); assert(s.highlighted==0);
    radar.setEnabled(false,s); assert(s.highlighted==-1);
}
