#version 330
#extension GL_ARB_separate_shader_objects : require

// Foodrework: this is Minecraft 26.3's own text shader with one addition, marked
// "Foodrework" below. It moves the plugin's bonus icons from the action bar (above the
// hotbar) to the top-right corner, into the same row as the vanilla effect icons.
// If Minecraft changes this file in a later version, copy the new vanilla file and
// add the marked part again.

#if !defined(IS_GUI) && !defined(IS_SEE_THROUGH)
#include <minecraft:fog.glsl>
#include <minecraft:sample_lightmap.glsl>
#endif

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
#if !defined(IS_GUI) && !defined(IS_SEE_THROUGH)
layout(location = 3) in ivec2 UV2;
#endif

#if !defined(IS_GUI) && !defined(IS_SEE_THROUGH)
uniform sampler2D Sampler2;
layout(location = 0) out float sphericalVertexDistance;
layout(location = 1) out float cylindricalVertexDistance;
#endif

layout(location = 2) out vec4 vertexColor;
layout(location = 3) out vec2 texCoord0;

void main() {
    vec3 pos = Position;

#if !defined(IS_GUI) && !defined(IS_SEE_THROUGH)
    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    vertexColor = Color * sample_lightmap(Sampler2, UV2);
#else
    vertexColor = Color;
#endif

#ifdef IS_GUI
    // --- Foodrework ---
    // The plugin colours each bonus glyph with a "secret" colour: red 254 marks it as ours,
    // green is the slot counted from the right edge (1 = rightmost), and blue says what it is:
    //   1      = the 24x24 effect frame,
    //   2      = the 18x18 icon that sits 3 pixels inside the frame,
    //   64-127 = one 6x8 timer character; blue minus 64 is how many pixels from the frame's
    //            left edge it starts. Timers sit on the bottom of the frame, like item counts.
    ivec3 marker = ivec3(round(Color.rgb * 255.0));
    bool isFrame = marker.b == 1;
    bool isIcon = marker.b == 2;
    bool isTimer = marker.b >= 64 && marker.b < 128;
    if (marker.r == 254 && marker.g > 0 && (isFrame || isIcon || isTimer)) {
        float guiWidth = 2.0 / ProjMat[0][0];
        vec2 size;
        vec2 inset;
        if (isFrame) {
            size = vec2(24.0);
            inset = vec2(0.0);
        } else if (isIcon) {
            size = vec2(18.0);
            inset = vec2(3.0);
        } else {
            size = vec2(6.0, 8.0);
            inset = vec2(float(marker.b - 64), 16.0);
        }
        // Same spot vanilla uses for the effect in that slot: x = width - 25 * slot, y = 1.
        vec2 topLeft = vec2(guiWidth - 25.0 * float(marker.g), 1.0) + inset;
        // Each glyph is a rectangle drawn as 4 corners in this order:
        // 0 = top left, 1 = bottom left, 2 = bottom right, 3 = top right.
        int corner = gl_VertexIndex % 4;
        vec2 offset = vec2(corner >= 2 ? size.x : 0.0, (corner == 1 || corner == 2) ? size.y : 0.0);
        pos.xy = topLeft + offset;
        // Draw the picture in its real colours instead of tinted by the secret colour.
        vertexColor = vec4(1.0, 1.0, 1.0, Color.a);
    }
#endif

    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    texCoord0 = UV0;
}
