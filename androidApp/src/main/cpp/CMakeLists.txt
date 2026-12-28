cmake_minimum_required(VERSION 3.22.1)
project(tamo_llama LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Optimize for mobile CPU & minimal binary size
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_COMMON OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(LLAMA_CURL OFF CACHE BOOL "" FORCE)
set(GGML_LLAMAFILE OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)

# Optimize llama.cpp & ggml even in Android Debug builds (avoids 20x slower -O0 matmul)
add_compile_options(-O3)

add_subdirectory(llama.cpp)

add_library(tamo_llama SHARED tamo_llama_jni.cpp)

target_include_directories(tamo_llama PRIVATE
    llama.cpp/include
    llama.cpp/ggml/include
)

target_compile_options(tamo_llama PRIVATE -O3 -fexceptions)

find_library(log-lib log)
find_library(android-lib android)

target_link_libraries(tamo_llama PRIVATE
    llama
    ${log-lib}
    ${android-lib}
)
