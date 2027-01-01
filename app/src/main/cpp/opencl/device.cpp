#include "kivrim_cl.h"
#include <ggml-backend.h>
#include <ggml-opencl.h>
#include <cstring>

namespace {
// This build enables ggml's Adreno kernels. Decline a different GPU rather
// than running a device-specific kernel on it. Never search private paths.
ggml_backend_dev_t probe() {
    void *driver = dlopen("libOpenCL.so", RTLD_NOW | RTLD_LOCAL);
    if (!driver) return nullptr;
    if (!kivrim_cl::bind(driver)) {
        dlclose(driver);
        return nullptr;
    }
    cl_platform_id platform{};
    cl_device_id gpu{};
    char name[256]{};
    if (clGetPlatformIDs(1,&platform,nullptr)!=CL_SUCCESS ||
        clGetDeviceIDs(platform,CL_DEVICE_TYPE_GPU,1,&gpu,nullptr)!=CL_SUCCESS ||
        clGetDeviceInfo(gpu,CL_DEVICE_NAME,sizeof(name),name,nullptr)!=CL_SUCCESS ||
        !std::strstr(name,"Adreno")) return nullptr;
    auto reg=ggml_backend_opencl_reg();
    if (!reg || !ggml_backend_reg_dev_count(reg)) return nullptr;
    auto device=ggml_backend_reg_dev_get(reg,0);
    if (ggml_backend_dev_type(device)!=GGML_BACKEND_DEVICE_TYPE_GPU) return nullptr;
    ggml_backend_register(reg);
    return device;
}
}
ggml_backend_dev_t kivrim_gpu() {
    static auto device=probe();
    return device;
}
