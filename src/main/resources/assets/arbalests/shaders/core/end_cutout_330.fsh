#version 330

// Cosmic particles on 1.21.11 to 26.2 (GLSL 330 includes); the shader itself is in include/end_cutout.glsl
#moj_import <minecraft:matrix.glsl>
#moj_import <minecraft:globals.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

in vec4 texProj0;
in vec2 texCord0;

#moj_import <arbalests:end_cutout.glsl>
