package io.github.barqallayl.burkan.designsystem

import org.junit.Test
import kotlin.test.assertEquals

class ThemeOptionsTest {

    @Test
    fun `an earlier install on a Samsung phone was in One UI, however it spells its name`() {
        assertEquals(AppStyle.OneUi, AppStyle.earlierDefaultFor("samsung"))
        assertEquals(AppStyle.OneUi, AppStyle.earlierDefaultFor("Samsung"))
    }

    @Test
    fun `an earlier install on any other phone was in Material`() {
        assertEquals(AppStyle.Material, AppStyle.earlierDefaultFor("Google"))
        assertEquals(AppStyle.Material, AppStyle.earlierDefaultFor(null))
    }
}
