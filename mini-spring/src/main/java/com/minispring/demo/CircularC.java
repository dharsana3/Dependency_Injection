package com.minispring.demo;

import com.minispring.annotations.Component;
import com.minispring.annotations.Inject;
import com.minispring.annotations.Lazy;

@Component
@Lazy
public class CircularC {
    @Inject
    public CircularC(CircularA a) {
    }
}

