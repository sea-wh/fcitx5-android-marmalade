# Zinnia 0.06 inference-only sources, licensed BSD (zinnia/COPYING).
add_library(handwriting-jni SHARED
        handwriting-jni.cpp
        zinnia/character.cpp
        zinnia/recognizer.cpp
        zinnia/feature.cpp
        zinnia/sexp.cpp)
set_target_properties(handwriting-jni PROPERTIES CXX_STANDARD 14 CXX_STANDARD_REQUIRED YES)
target_include_directories(handwriting-jni PRIVATE zinnia)
target_compile_definitions(handwriting-jni PRIVATE
        HAVE_SYS_TYPES_H HAVE_SYS_STAT_H HAVE_FCNTL_H HAVE_STRING_H
        HAVE_SYS_MMAN_H HAVE_UNISTD_H HAVE_MMAP WORDS_LITENDIAN)
target_compile_options(handwriting-jni PRIVATE -Wno-deprecated-declarations)
