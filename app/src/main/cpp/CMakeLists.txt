cmake_minimum_required(VERSION 3.22.1)
project(macho_jni LANGUAGES C CXX)

option(MACHO_WITH_CACTUS "Link the pinned Cactus 4 Android ARM64 runtime" OFF)
set(CACTUS_NATIVE_ROOT "" CACHE PATH "Directory containing cactus.h and libcactus.a")

add_library(macho_jni SHARED macho_jni.cpp)
target_compile_features(macho_jni PRIVATE cxx_std_17)
target_compile_options(macho_jni PRIVATE -Wall -Wextra)

if(MACHO_WITH_CACTUS)
    if(NOT EXISTS "${CACTUS_NATIVE_ROOT}/cactus.h")
        message(FATAL_ERROR "MACHO_WITH_CACTUS=ON but cactus.h is missing. Run scripts/fetch_mirage_assets.sh.")
    endif()
    if(NOT EXISTS "${CACTUS_NATIVE_ROOT}/libcactus.a")
        message(FATAL_ERROR "MACHO_WITH_CACTUS=ON but libcactus.a is missing. Run scripts/fetch_mirage_assets.sh.")
    endif()

    add_library(cactus_engine STATIC IMPORTED GLOBAL)
    set_target_properties(cactus_engine PROPERTIES
        IMPORTED_LOCATION "${CACTUS_NATIVE_ROOT}/libcactus.a"
    )
    target_include_directories(macho_jni PRIVATE "${CACTUS_NATIVE_ROOT}")
    target_compile_definitions(macho_jni PRIVATE MACHO_WITH_CACTUS=1)
    target_link_libraries(macho_jni PRIVATE cactus_engine android log m dl c++_shared)
else()
    target_compile_definitions(macho_jni PRIVATE MACHO_WITH_CACTUS=0)
    target_link_libraries(macho_jni PRIVATE log)
endif()
