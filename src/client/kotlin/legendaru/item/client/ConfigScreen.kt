package legendaru.item.client

import legendaru.item.config.ModConfig
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

class ConfigScreen(private val parent: Screen?) : Screen(Component.literal("Настройки Legendaru Item")) {

    private sealed class Entry {
        abstract val label: String
        abstract var currentY: Int

        class IntEntry(
            override val label: String,
            val getter: () -> Int,
            val setter: (Int) -> Unit,
            var box: EditBox? = null
        ) : Entry() {
            override var currentY: Int = 0
        }

        class DoubleEntry(
            override val label: String,
            val getter: () -> Double,
            val setter: (Double) -> Unit,
            var box: EditBox? = null
        ) : Entry() {
            override var currentY: Int = 0
        }

        class BoolEntry(
            override val label: String,
            val getter: () -> Boolean,
            val setter: (Boolean) -> Unit,
            var value: Boolean = getter(),
            var button: Button? = null
        ) : Entry() {
            override var currentY: Int = 0
        }
    }

    private val entries = mutableListOf<Entry>()
    private var scrollOffset = 0
    private var maxScroll = 0

    override fun init() {
        entries.clear()
        val cfg = ModConfig.data

        // Плавильная кирка
        entries += Entry.IntEntry("Кирка: переплавок за ведро лавы", { cfg.smeltsPerLavaBucket }, { cfg.smeltsPerLavaBucket = it })
        entries += Entry.IntEntry("Кирка: макс. вёдер лавы", { cfg.maxLavaBuckets }, { cfg.maxLavaBuckets = it })

        // Теневой клинок
        entries += Entry.IntEntry("Клинок: полная невидимость (сек)", { cfg.shadowBladeFullInvisibilitySeconds }, { cfg.shadowBladeFullInvisibilitySeconds = it })
        entries += Entry.IntEntry("Клинок: эффект невидимости (сек)", { cfg.shadowBladeInvisibilitySeconds }, { cfg.shadowBladeInvisibilitySeconds = it })
        entries += Entry.IntEntry("Теневой клинок: скорость (сек)", { cfg.shadowBladeSpeedSeconds }, { cfg.shadowBladeSpeedSeconds = it })
        entries += Entry.IntEntry("Теневой клинок: уровень скорости", { cfg.shadowBladeSpeedLevel }, { cfg.shadowBladeSpeedLevel = it })
        entries += Entry.IntEntry("Теневой клинок: перезарядка (сек)", { cfg.shadowBladeCooldownSeconds }, { cfg.shadowBladeCooldownSeconds = it })
        entries += Entry.IntEntry("Теневой клинок: расход прочности", { cfg.shadowBladeDurabilityCost }, { cfg.shadowBladeDurabilityCost = it })

        // Катана Дракона
        entries += Entry.DoubleEntry("Катана Дракона: дистанция телепорта", { cfg.dragonKatanaTeleportDistance }, { cfg.dragonKatanaTeleportDistance = it })
        entries += Entry.IntEntry("Катана Дракона: зарядов телепорта", { cfg.dragonKatanaMaxCharges }, { cfg.dragonKatanaMaxCharges = it })
        entries += Entry.IntEntry("Катана Дракона: перезарядка (сек)", { cfg.dragonKatanaCooldownSeconds }, { cfg.dragonKatanaCooldownSeconds = it })
        entries += Entry.IntEntry("Катана Дракона: расход прочности", { cfg.dragonKatanaDurabilityCost }, { cfg.dragonKatanaDurabilityCost = it })

        // Гром-секира
        entries += Entry.DoubleEntry("Гром-секира: урон от броска", { cfg.thunderAxeThrowDamage }, { cfg.thunderAxeThrowDamage = it })
        entries += Entry.IntEntry("Гром-секира: перезарядка (сек)", { cfg.thunderAxeCooldownSeconds }, { cfg.thunderAxeCooldownSeconds = it })
        entries += Entry.BoolEntry("Гром-секира: молния при ударе вблизи", { cfg.thunderAxeStrikeOnHit }, { cfg.thunderAxeStrikeOnHit = it })

        // Скалковый арбалет
        entries += Entry.DoubleEntry("Скалковый арбалет: урон (ХП)", { cfg.sculkCrossbowDamage }, { cfg.sculkCrossbowDamage = it })
        entries += Entry.IntEntry("Скалковый арбалет: перезарядка (сек)", { cfg.sculkCrossbowCooldownSeconds }, { cfg.sculkCrossbowCooldownSeconds = it })
        entries += Entry.IntEntry("Скалковый арбалет: радиус скалка", { cfg.sculkCrossbowSculkRadius }, { cfg.sculkCrossbowSculkRadius = it })
        entries += Entry.IntEntry("Скалковый арбалет: расход прочности", { cfg.sculkCrossbowDurabilityCost }, { cfg.sculkCrossbowDurabilityCost = it })

        // Гастер-Бластер
        entries += Entry.DoubleEntry("Гастер-Бластер: общий урон (ХП)", { cfg.gasterBlasterDamage }, { cfg.gasterBlasterDamage = it })
        entries += Entry.DoubleEntry("Гастер-Бластер: дальность луча", { cfg.gasterBlasterRange }, { cfg.gasterBlasterRange = it })
        entries += Entry.IntEntry("Гастер-Бластер: перезарядка (сек)", { cfg.gasterBlasterCooldownSeconds }, { cfg.gasterBlasterCooldownSeconds = it })
        entries += Entry.IntEntry("Гастер-Бластер: расход прочности", { cfg.gasterBlasterDurabilityCost }, { cfg.gasterBlasterDurabilityCost = it })

        // Ограничения мира и Булава
        entries += Entry.IntEntry("Максимум булав в мире", { cfg.maxMacesInWorld }, { cfg.maxMacesInWorld = it })
        entries += Entry.IntEntry("Булава: перезарядка (сек)", { cfg.maceCooldownSeconds }, { cfg.maceCooldownSeconds = it })
        entries += Entry.BoolEntry("Булава: КД только в падении", { cfg.maceCooldownOnlyOnSmash }, { cfg.maceCooldownOnlyOnSmash = it })

        val fieldX = this.width / 2 + 65
        val fieldWidth = 85

        for (entry in entries) {
            when (entry) {
                is Entry.IntEntry -> {
                    val box = EditBox(this.font, fieldX, 0, fieldWidth, 18, Component.literal(entry.label))
                    box.value = entry.getter().toString()
                    box.setFilter { s -> s.isEmpty() || s.all { it.isDigit() } }
                    entry.box = box
                    addRenderableWidget(box)
                }
                is Entry.DoubleEntry -> {
                    val box = EditBox(this.font, fieldX, 0, fieldWidth, 18, Component.literal(entry.label))
                    box.value = entry.getter().toString()
                    box.setFilter { s -> s.isEmpty() || s.all { it.isDigit() || it == '.' } }
                    entry.box = box
                    addRenderableWidget(box)
                }
                is Entry.BoolEntry -> {
                    val btn = Button.builder(Component.literal(if (entry.value) "§aВКЛ" else "§cВЫКЛ")) { b ->
                        entry.value = !entry.value
                        b.message = Component.literal(if (entry.value) "§aВКЛ" else "§cВЫКЛ")
                    }.bounds(fieldX, 0, fieldWidth, 18).build()
                    entry.button = btn
                    addRenderableWidget(btn)
                }
            }
        }

        val rowHeight = 24
        val totalContentHeight = entries.size * rowHeight
        val visibleHeight = this.height - 80
        maxScroll = (totalContentHeight - visibleHeight).coerceAtLeast(0)
        scrollOffset = scrollOffset.coerceIn(0, maxScroll)
        updatePositions()

        addRenderableWidget(
            Button.builder(Component.literal("Сохранить и выйти")) {
                saveAndClose()
            }.bounds(this.width / 2 - 155, this.height - 28, 150, 20).build()
        )

        addRenderableWidget(
            Button.builder(Component.literal("Отмена")) {
                this.minecraft?.setScreen(parent)
            }.bounds(this.width / 2 + 5, this.height - 28, 150, 20).build()
        )
    }

    private fun updatePositions() {
        val startY = 38 - scrollOffset
        val rowHeight = 24
        val topLimit = 32
        val bottomLimit = this.height - 38

        entries.forEachIndexed { index, entry ->
            val y = startY + index * rowHeight
            entry.currentY = y
            val visible = y in topLimit..(bottomLimit - 18)

            when (entry) {
                is Entry.IntEntry -> entry.box?.let {
                    it.y = y
                    it.visible = visible
                }
                is Entry.DoubleEntry -> entry.box?.let {
                    it.y = y
                    it.visible = visible
                }
                is Entry.BoolEntry -> entry.button?.let {
                    it.y = y
                    it.visible = visible
                }
            }
        }
    }

    private fun saveAndClose() {
        for (entry in entries) {
            when (entry) {
                is Entry.IntEntry -> {
                    entry.box?.value?.toIntOrNull()?.let { entry.setter(it) }
                }
                is Entry.DoubleEntry -> {
                    entry.box?.value?.toDoubleOrNull()?.let { entry.setter(it) }
                }
                is Entry.BoolEntry -> {
                    entry.setter(entry.value)
                }
            }
        }
        ModConfig.save()
        this.minecraft?.setScreen(parent)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        if (maxScroll in 1..Int.MAX_VALUE) {
            scrollOffset = (scrollOffset - (scrollY * 18).toInt()).coerceIn(0, maxScroll)
            updatePositions()
            return true
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
    }

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.render(graphics, mouseX, mouseY, partialTick)

        graphics.drawCenteredString(this.font, this.title, this.width / 2, 14, 0xFFFFFFFF.toInt())

        val labelX = this.width / 2 - 165
        val topLimit = 32
        val bottomLimit = this.height - 38

        for (entry in entries) {
            val y = entry.currentY
            if (y in topLimit..(bottomLimit - 18)) {
                graphics.drawString(this.font, entry.label, labelX, y + 5, 0xFFE0E0E0.toInt(), true)
            }
        }
    }

    override fun onClose() {
        this.minecraft?.setScreen(parent)
    }
}
