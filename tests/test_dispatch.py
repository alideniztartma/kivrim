import importlib.util
import pathlib
import unittest

path = pathlib.Path(__file__).resolve().parents[1] / "app/src/main/cpp/opencl/dispatch.py"
spec = importlib.util.spec_from_file_location("dispatch", path)
dispatch = importlib.util.module_from_spec(spec)
spec.loader.exec_module(dispatch)


class DriverTest(unittest.TestCase):
    def test_required_symbols(self):
        names = ["clGetPlatformIDs", "clGetDeviceIDs", "clGetDeviceInfo", "clFinish"]
        decls = "\n".join("CL_API_CALL\n" + name + "(void);" for name in names)
        generated = dispatch.render(decls, [" ".join(names[:3]) + " /* clFinish() */"])
        for name in names[:3]:
            self.assertIn('dlsym(library, "' + name + '")', generated)
            self.assertIn("if (!p_" + name + ") return false;", generated)
        self.assertNotIn("clFinish", generated)
        with self.assertRaises(ValueError):
            dispatch.render("", [])
