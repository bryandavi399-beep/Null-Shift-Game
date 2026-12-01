#pragma once
#include <array>
#include <cmath>

struct Mob { float x, y; bool hostile, alive; };
struct Scene {
    float ambient = 0.18f;
    bool reveal = false;
    int highlighted = -1;
    std::array<Mob,4> mobs{{{3,0,true,true},{1,1,false,true},{2,0,true,false},{5,0,true,true}}};
};
class Module {
public:
    virtual ~Module() = default;
    bool enabled() const { return active; }
    void setEnabled(bool value, Scene& scene) {
        if (active == value) return;
        active = value;
        if (active) onEnable(scene); else onDisable(scene);
    }
    virtual void onTick(Scene&, float) {}
protected:
    virtual void onEnable(Scene&) {}
    virtual void onDisable(Scene&) {}
private:
    bool active = false;
};
class Fullbright final : public Module {
    float previous = 0;
    void onEnable(Scene& s) override { previous = s.ambient; s.ambient = 1.0f; }
    void onDisable(Scene& s) override { s.ambient = previous; }
};
class XRay final : public Module {
    void onEnable(Scene& s) override { s.reveal = true; }
    void onDisable(Scene& s) override { s.reveal = false; }
};
class MobRadar final : public Module {
public:
    float radius = 4;
    void onTick(Scene& s, float) override {
        s.highlighted = -1;
        if (!enabled()) return;
        float best = radius * radius;
        for (unsigned i=0; i<s.mobs.size(); ++i) {
            const auto& m=s.mobs[i];
            const float distance=m.x*m.x + m.y*m.y;
            if (m.hostile && m.alive && distance <= best) {
                best = distance;
                s.highlighted = static_cast<int>(i);
            }
        }
    }
    void onDisable(Scene& s) override { s.highlighted = -1; }
};
