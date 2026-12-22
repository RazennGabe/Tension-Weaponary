#version 150

// Cosmic particles up to 1.21.5 (plain uniforms); the shader itself is in include/end_cutout.glsl
#moj_import <minecraft:matrix.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

uniform float GameTime;

in vec4 texProj0;
in vec2 texCord0;

#moj_import <arbalests:end_cutout.glsl>
