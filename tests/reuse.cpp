#include "reuse.h"
#include <cassert>
#include <iostream>
using V=std::vector<int>;
int main(){
    for (int a=0;a<64;++a) for (int b=0;b<64;++b) for (bool ok:{false,true}) {
        auto sequence=[](int k) { V v; while (k>0) {v.push_back(k%2);k/=2;} return v; };
        auto c=sequence(a), p=sequence(b);
        int want=0;
        while (want<int(c.size()) && want<int(p.size())-1 && p[want]==c[want]) ++want;
        bool reset=false,trimmed=false;
        int old=c.size();
        auto n=kivrim::align(c,p,[&](int i){trimmed=true;assert(i==want);return ok;},[&]{reset=true;});
        assert(trimmed==(want>0 && want<old));
        if (trimmed && !ok) want=0;
        assert(reset==(want==0));
        assert(n==size_t(want) && c==V(p.begin(),p.begin()+want));
    }
    std::cout<<"8192 cache transitions OK\n";
}
