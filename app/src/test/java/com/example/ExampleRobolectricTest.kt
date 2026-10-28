package com.example

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.sentinel.ui.SentinelViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Sentinel Lab", appName)
  }

  @Test
  fun `AndroidViewModelFactory can instantiate SentinelViewModel`() {
    val application = ApplicationProvider.getApplicationContext<Application>()
    val factory = ViewModelProvider.AndroidViewModelFactory.getInstance(application)
    val viewModel = factory.create(SentinelViewModel::class.java)
    assertNotNull(viewModel)
    assertEquals("BTC/USDT", viewModel.selectedSymbol.value)
    assertEquals(com.example.sentinel.ui.AppLanguage.RU, viewModel.language.value)
    viewModel.toggleLanguage()
    assertEquals(com.example.sentinel.ui.AppLanguage.EN, viewModel.language.value)
    viewModel.toggleLanguage()
    assertEquals(com.example.sentinel.ui.AppLanguage.RU, viewModel.language.value)
  }
}

