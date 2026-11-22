/*
 * Copyright 2026 rbenrejeb
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.rejeb.flexui.notify

import android.app.Notification
import android.app.Person
import io.github.rejeb.flexui.core.notify.NotificationRules
import io.github.rejeb.flexui.FlexApplication
import io.github.rejeb.flexui.apps.context
import io.github.rejeb.flexui.fakes.FakeAppGraph
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNotificationListenerService

@RunWith(RobolectricTestRunner::class)
class NotificationRepositoryTest {
    private val scope = TestScope()
    private val repo = NotificationRepository(context, scope)
    private val listener = newListener()

    @Test fun connectLoadsActiveThenFollowsPostsAndRemovals() {
        listener.shadow.addActiveNotification("com.chat", 1, note("Ana", "Hi"))
        repo.attach(listener); assertEquals(listOf("com.chat"), repo.items.value.map { it.app }); assertTrue(repo.connected.value)
        val mail = listener.post("com.mail", 2, note("Bob", "Lunch?"), repo); assertEquals(2, repo.items.value.size)
        repo.removed(listener.activeNotifications.first { it.key == mail }); assertEquals(listOf("com.chat"), repo.items.value.map { it.app })
    }

    @Test fun anUpdateReplacesTheNotification() {
        repo.attach(listener); listener.post("com.chat", 1, note("Ana", "Hi"), repo); listener.post("com.chat", 1, note("Ana", "Hi again"), repo)
        assertEquals(listOf("Hi again"), repo.items.value.map { it.text })
    }

    @Test fun itemsCarryWhatTheRulesNeed() {
        repo.attach(listener)
        listener.post("com.chat", 1, note("Ana", "Hi"), repo)
        listener.post("com.music", 2, note("Song", "Artist") { setStyle(Notification.MediaStyle()) }, repo)
        listener.post("com.nav", 3, note("Route", "5 min") { setOngoing(true) }, repo)
        listener.post("com.chat", 4, note("Chat", "2 new") { setGroup("g"); setGroupSummary(true) }, repo)
        val (chat, music, nav, summary) = repo.items.value.sortedBy { it.title.length }.let { l -> listOf(l.first { it.title == "Ana" }, l.first { it.app == "com.music" }, l.first { it.app == "com.nav" }, l.first { it.title == "Chat" }) }
        assertEquals(Triple("Ana", "Hi", 0), Triple(chat.title, chat.text, chat.userId)); assertFalse(chat.ongoing || chat.media || chat.groupSummary)
        assertTrue(music.media); assertTrue(nav.ongoing); assertTrue(summary.groupSummary)
    }

    @Test fun disconnectClearsItems() {
        listener.shadow.addActiveNotification("com.chat", 1, note("Ana", "Hi")); repo.attach(listener)
        repo.detach(); assertEquals(emptyList<Any>(), repo.items.value); assertFalse(repo.connected.value)
    }

    @Test fun noAccessAsksNothing() {
        setNotificationAccess(false); repo.check()
        assertEquals(ListenerState.NO_ACCESS, repo.state.value); assertEquals(0, ShadowNotificationListenerService.getRebindRequestCount())
    }

    @Test fun stoppedListenerAsksToRebind() = scope.runTest {
        setNotificationAccess(true); repo.check(); repo.check() // the second look, while waiting, asks nothing more
        assertEquals(1, ShadowNotificationListenerService.getRebindRequestCount())
        assertEquals(ListenerState.CONNECTED, repo.state.value) // access is on; it may still connect
        testScheduler.advanceTimeBy(10_001); assertEquals(ListenerState.STOPPED, repo.state.value)
        repo.attach(listener); assertEquals(ListenerState.CONNECTED, repo.state.value)
    }

    @Test fun aRebindThatConnectsIsNotStopped() = scope.runTest {
        setNotificationAccess(true); repo.check(); repo.attach(listener)
        testScheduler.advanceTimeBy(10_001); assertEquals(ListenerState.CONNECTED, repo.state.value)
    }

    @Test fun cancelAsksTheListener() {
        val key = listener.shadow.addActiveNotification("com.chat", 1, note("Ana", "Hi")); repo.attach(listener)
        repo.cancel(listOf(key))
        assertEquals(0, listener.activeNotifications.size); assertEquals(emptyList<Any>(), repo.items.value)
    }

    @Test fun openSendsTheContentIntentAndClearsAnAutoCancelOne() {
        repo.attach(listener)
        val key = listener.post("com.chat", 1, note("Ana", "Hi", opens = "flex.test.OPEN") { setAutoCancel(true) }, repo)
        repo.open(key)
        assertEquals("flex.test.OPEN", shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity.action)
        assertEquals(0, listener.activeNotifications.size)
    }

    @Test fun openKeepsANotificationThatStays() {
        repo.attach(listener); val key = listener.post("com.chat", 1, note("Ana", "Hi", opens = "flex.test.OPEN"), repo)
        repo.open(key); assertEquals(1, listener.activeNotifications.size)
    }

    // ---- conversations: one notification per chat, updated with each message (Messages, WhatsApp, Signal…) ----
    private val me = Person.Builder().setName("Me").build()
    private val ana = Person.Builder().setName("Ana").build()
    private fun chat(vararg messages: Pair<Person?, String>, build: Notification.MessagingStyle.() -> Unit = {}): Notification {
        val style = Notification.MessagingStyle(me).apply(build)
        messages.forEachIndexed { i, (who, text) -> style.addMessage(text, 1_000L * (i + 1), who) }
        return note("Ana", messages.last().second, opens = "flex.test.OPEN") { setStyle(style) }
    }

    @Test fun eachMessageOfAConversationCounts() {
        repo.attach(listener)
        listener.post("com.chat", 1, chat(ana to "one"), repo)
        listener.post("com.chat", 1, chat(ana to "one", ana to "two"), repo)
        listener.post("com.chat", 1, chat(ana to "one", ana to "two", ana to "three"), repo)
        val items = repo.items.value.sortedBy { it.postedAt }
        assertEquals(listOf("one", "two", "three"), items.map { it.text })
        assertEquals(listOf("Ana", "Ana", "Ana"), items.map { it.title })
        assertEquals(listOf(1_000L, 2_000L, 3_000L), items.map { it.postedAt })
        assertEquals(3, NotificationRules.countFor("com.chat", 0, items))
    }

    @Test fun ownRepliesDoNotCount() {
        repo.attach(listener)
        listener.post("com.chat", 1, chat(ana to "hi", null to "hello", ana to "you there?"), repo)
        assertEquals(listOf("hi", "you there?"), repo.items.value.sortedBy { it.postedAt }.map { it.text })
    }

    @Test fun aConversationWithOnlyOwnRepliesStaysOneNotification() {
        repo.attach(listener)
        listener.post("com.chat", 1, chat(null to "on my way"), repo)
        // As Android shows it (its title then names the last sender: the user).
        assertEquals(listOf("on my way"), repo.items.value.map { it.text })
    }

    @Test fun aGroupMessageNamesItsSenderAndGroup() {
        repo.attach(listener)
        listener.post("com.chat", 1, chat(ana to "dinner?") { setConversationTitle("Family"); setGroupConversation(true) }, repo)
        assertEquals(listOf("Ana · Family"), repo.items.value.map { it.title })
    }

    @Test fun removingAConversationRemovesAllItsMessages() {
        repo.attach(listener)
        val key = listener.post("com.chat", 1, chat(ana to "one", ana to "two"), repo)
        listener.post("com.mail", 2, note("Bob", "Lunch?"), repo)
        repo.removed(listener.activeNotifications.last { it.key == key })
        assertEquals(listOf("com.mail"), repo.items.value.map { it.app })
    }

    @Test fun dismissingOneMessageDismissesTheConversation() {
        repo.attach(listener); listener.post("com.chat", 1, chat(ana to "one", ana to "two"), repo)
        repo.cancel(listOf(repo.items.value.first().key))
        assertEquals(0, listener.activeNotifications.size); assertEquals(emptyList<Any>(), repo.items.value)
    }

    @Test fun openingAMessageOpensTheConversation() {
        repo.attach(listener); listener.post("com.chat", 1, chat(ana to "one", ana to "two"), repo)
        repo.open(repo.items.value.last().key)
        assertEquals("flex.test.OPEN", shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity.action)
    }

    @Test fun theListenerFeedsTheAppsRepository() {
        val graph = FakeAppGraph(); (RuntimeEnvironment.getApplication() as FlexApplication).graph = graph
        listener.shadow.addActiveNotification("com.chat", 1, note("Ana", "Hi"))
        listener.onListenerConnected(); assertEquals(1, graph.notifications.items.value.size)
        listener.onListenerDisconnected(); assertFalse(graph.notifications.connected.value)
    }
}
