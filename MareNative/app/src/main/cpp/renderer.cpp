#include "modules.hpp"
#include "imgui.h"
#include "imgui_impl_opengl3.h"
#include <GLES3/gl3.h>
#include <jni.h>
#include <chrono>
#include <algorithm>

namespace {
Scene scene;
Fullbright bright;
XRay xray;
MobRadar radar;
using Clock = std::chrono::steady_clock;
Clock::time_point last;
float scale = 1;
void toggle(const char* label, Module& module) {
    bool enabled = module.enabled();
    if (ImGui::Checkbox(label, &enabled)) module.setEnabled(enabled, scene);
}
void drawScene(float w, float h) {
    auto* layer = ImGui::GetBackgroundDrawList();
    const float tile = std::min(w/12, h/9);
    const ImVec2 origin(w/2-6*tile,h/2-2*tile);
    for (int y=0; y<5; ++y) for (int x=0; x<12; ++x) {
        const ImVec2 p(origin.x+x*tile, origin.y+y*tile);
        const ImVec2 q(p.x+tile-1,p.y+tile-1);
        const bool ore = (x+3*y)%7 == 1;
        const int light = static_cast<int>((100+(x+y)%3*12)*scene.ambient);
        if (ore) layer->AddRectFilled({p.x+tile*.2f,p.y+tile*.2f},
            {q.x-tile*.2f,q.y-tile*.2f}, IM_COL32(58,213,188,255));
        if (!scene.reveal) layer->AddRectFilled(p,q,IM_COL32(light,light,light,255));
    }
    for (unsigned i=0; i<scene.mobs.size(); ++i) {
        const auto& m=scene.mobs[i];
        if (!m.alive) continue;
        ImVec2 p(w/2+m.x*tile,origin.y+(m.y+2)*tile);
        layer->AddCircleFilled(p,tile*.12f,m.hostile ? IM_COL32(232,115,93,255) : IM_COL32(112,185,116,255));
        if (int(i)==scene.highlighted) layer->AddCircle(p,tile*.23f,IM_COL32(255,220,112,255),20,3);
    }
}
}
extern "C" JNIEXPORT void JNICALL Java_br_mare_lab_Main_init(JNIEnv*,jclass,jfloat density) {
    if (ImGui::GetCurrentContext()) return;
    ImGui::CreateContext();
    scale = std::max(1.f,density);
    auto& io = ImGui::GetIO();
    io.IniFilename = nullptr;
    ImFontConfig font;
    font.SizePixels = 16*scale;
    io.Fonts->AddFontDefault(&font);
    ImGui::GetStyle().ScaleAllSizes(scale);
    ImGui_ImplOpenGL3_Init("#version 300 es");
    last=Clock::now();
}
extern "C" JNIEXPORT void JNICALL Java_br_mare_lab_Main_shutdown(JNIEnv*,jclass) {
    if (!ImGui::GetCurrentContext()) return;
    ImGui_ImplOpenGL3_Shutdown();
    ImGui::DestroyContext();
}
extern "C" JNIEXPORT void JNICALL Java_br_mare_lab_Main_touch(JNIEnv*,jclass,jfloat x,jfloat y,jint action) {
    if (!ImGui::GetCurrentContext()) return;
    auto& io=ImGui::GetIO();
    io.AddMouseSourceEvent(ImGuiMouseSource_TouchScreen);
    io.AddMousePosEvent(x,y);
    if (action==0) io.AddMouseButtonEvent(0,true);
    if (action==1 || action==3) io.AddMouseButtonEvent(0,false);
}
extern "C" JNIEXPORT void JNICALL Java_br_mare_lab_Main_draw(JNIEnv*,jclass,jint w,jint h) {
    if (!ImGui::GetCurrentContext() || w<=0 || h<=0) return;
    auto now=Clock::now();
    auto& io=ImGui::GetIO();
    io.DisplaySize=ImVec2(float(w),float(h));
    io.DeltaTime=std::clamp(std::chrono::duration<float>(now-last).count(),0.001f,0.1f);
    last=now;
    ImGui_ImplOpenGL3_NewFrame();
    ImGui::NewFrame();
    ImGui::SetNextWindowPos({12*scale,32*scale},ImGuiCond_FirstUseEver);
    ImGui::Begin("Mare | Cena local",nullptr,ImGuiWindowFlags_AlwaysAutoResize);
    toggle("Fullbright",bright);
    toggle("X-Ray",xray);
    toggle("Radar PvE",radar);
    if (radar.enabled()) ImGui::SliderFloat("Raio",&radar.radius,1,8,"%.1f");
    ImGui::End();
    radar.onTick(scene,io.DeltaTime);
    drawScene(float(w),float(h));
    ImGui::Render();
    glViewport(0,0,w,h);
    glClearColor(.04,.07,.09,1);
    glClear(GL_COLOR_BUFFER_BIT);
    ImGui_ImplOpenGL3_RenderDrawData(ImGui::GetDrawData());
}
