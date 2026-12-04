package com.fgc.app;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModulithTest {

	@Test
	void modulesRespectTheirBoundaries() {
		ApplicationModules.of(AppApplication.class).verify();
	}

}
