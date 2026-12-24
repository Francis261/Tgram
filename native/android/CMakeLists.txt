cmake_minimum_required(VERSION 3.22.1)
project(tygram_tdjson_jni LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Provided by GitHub Actions or local build: path to TDLib source root and built libtdjson.so
if(NOT DEFINED TDLIB_SOURCE_DIR)
    message(FATAL_ERROR "TDLIB_SOURCE_DIR must point to the TDLib repository root.")
endif()
if(NOT DEFINED TDLIB_BUILD_DIR)
    message(FATAL_ERROR "TDLIB_BUILD_DIR must point to the TDLib CMake build directory for this ABI.")
endif()
if(NOT DEFINED TDLIB_SHARED_LIB)
    message(FATAL_ERROR "TDLIB_SHARED_LIB must point to the compiled libtdjson.so for this ABI.")
endif()

add_library(tdjson SHARED IMPORTED)
set_target_properties(tdjson PROPERTIES
    IMPORTED_LOCATION "${TDLIB_SHARED_LIB}"
)

add_library(tygram_tdjson_jni SHARED tdjson_jni_wrapper.cpp)
target_include_directories(tygram_tdjson_jni PRIVATE
    "${TDLIB_SOURCE_DIR}"
    "${TDLIB_BUILD_DIR}"
)
target_link_libraries(tygram_tdjson_jni PRIVATE tdjson)

# Ensure 16 KB ELF alignment for Android 15+ / Google Play compliance.
target_link_options(tygram_tdjson_jni PRIVATE "-Wl,-z,max-page-size=16384")
