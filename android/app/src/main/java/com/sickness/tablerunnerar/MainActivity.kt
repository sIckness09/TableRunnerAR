package com.sickness.tablerunnerar

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.ar.core.HitResult
import com.google.ar.sceneform.AnchorNode
import com.google.ar.sceneform.Node
import com.google.ar.sceneform.math.Quaternion
import com.google.ar.sceneform.math.Vector3
import com.google.ar.sceneform.rendering.Color as SceneColor
import com.google.ar.sceneform.rendering.Material
import com.google.ar.sceneform.rendering.MaterialFactory
import com.google.ar.sceneform.rendering.ShapeFactory
import com.google.ar.sceneform.ux.ArFragment
import java.util.concurrent.CompletableFuture
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MainActivity : AppCompatActivity() {
    private lateinit var arFragment: ArFragment
    private lateinit var hint: TextView
    private lateinit var joystick: JoystickView
    private lateinit var resetButton: Button
    private var anchorNode: AnchorNode? = null
    private var actor: Node? = null
    private var shadow: Node? = null
    private var leftArm: Node? = null
    private var rightArm: Node? = null
    private var leftLeg: Node? = null
    private var rightLeg: Node? = null
    private var inputX = 0f
    private var inputY = 0f
    private var positionX = 0f
    private var positionZ = 0f
    private var elapsed = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)
        root.id = View.generateViewId()
        setContentView(root)

        arFragment = ArFragment()
        supportFragmentManager.beginTransaction().add(root.id, arFragment).commit()
        supportFragmentManager.executePendingTransactions()

        addControls(root)
        arFragment.setOnTapArPlaneListener { hit, _, _ ->
            if (anchorNode == null) placeRunner(hit)
        }
        arFragment.arSceneView.scene.addOnUpdateListener { frameTime ->
            updateRunner(frameTime.deltaSeconds)
        }
    }

    private fun addControls(root: FrameLayout) {
        hint = TextView(this).apply {
            text = "Наведите камеру на стол и коснитесь поверхности"
            setTextColor(Color.WHITE)
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(12), dp(18), dp(12))
            background = roundedBackground(0x99000000.toInt(), 14f)
        }
        root.addView(hint, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ).apply { topMargin = dp(18) })

        joystick = JoystickView(this).apply {
            visibility = View.GONE
            onValueChanged = { x, y ->
                inputX = x
                inputY = y
            }
        }
        root.addView(joystick, FrameLayout.LayoutParams(dp(148), dp(148), Gravity.BOTTOM or Gravity.START).apply {
            leftMargin = dp(22)
            bottomMargin = dp(26)
        })

        resetButton = Button(this).apply {
            text = "Заново"
            visibility = View.GONE
            setOnClickListener { resetGame() }
        }
        root.addView(resetButton, FrameLayout.LayoutParams(dp(112), dp(56), Gravity.BOTTOM or Gravity.END).apply {
            rightMargin = dp(20)
            bottomMargin = dp(38)
        })
    }

    private fun placeRunner(hit: HitResult) {
        val placement = AnchorNode(hit.createAnchor()).also {
            it.setParent(arFragment.arSceneView.scene)
        }
        anchorNode = placement
        hint.text = "Управляйте персонажем джойстиком"
        joystick.visibility = View.VISIBLE
        resetButton.visibility = View.VISIBLE
        createRunner(placement)
    }

    private fun createRunner(placement: AnchorNode) {
        val colors = listOf(
            Color.rgb(255, 199, 135),
            Color.rgb(255, 122, 31),
            Color.rgb(56, 31, 20),
            Color.rgb(31, 71, 184),
            Color.WHITE,
            Color.rgb(48, 38, 35)
        )
        val materials = colors.map { color ->
            MaterialFactory.makeOpaqueWithColor(this, SceneColor(color))
        }
        CompletableFuture.allOf(*materials.toTypedArray()).thenRun {
            runOnUiThread {
                if (isFinishing || anchorNode !== placement) return@runOnUiThread
                val resolved = materials.map { it.getNow(null) }
                if (resolved.any { it == null }) return@runOnUiThread
                buildModel(
                    placement,
                    resolved[0]!!,
                    resolved[1]!!,
                    resolved[2]!!,
                    resolved[3]!!,
                    resolved[4]!!,
                    resolved[5]!!
                )
            }
        }
    }

    private fun buildModel(
        placement: AnchorNode,
        skin: Material,
        orange: Material,
        hair: Material,
        blue: Material,
        white: Material,
        shadowMaterial: Material
    ) {
        fun sphere(parent: Node, radius: Float, color: Material, position: Vector3, scale: Vector3 = Vector3.one()): Node {
            return Node().apply {
                setParent(parent)
                localPosition = position
                localScale = scale
                renderable = ShapeFactory.makeSphere(radius, Vector3.zero(), color)
            }
        }

        fun limb(parent: Node, radius: Float, length: Float, color: Material, position: Vector3): Node {
            return Node().apply {
                setParent(parent)
                localPosition = position
                renderable = ShapeFactory.makeCylinder(radius, length, Vector3.zero(), color)
            }
        }

        val actorNode = Node().apply { setParent(placement) }
        actor = actorNode
        sphere(placement, 0.11f, shadowMaterial, Vector3(0f, 0.004f, 0f), Vector3(1f, 0.025f, 0.58f)).also {
            shadow = it
        }

        sphere(actorNode, 0.055f, orange, Vector3(0f, 0.145f, 0f), Vector3(0.82f, 1.15f, 0.65f))
        sphere(actorNode, 0.075f, skin, Vector3(0f, 0.27f, 0f))
        sphere(actorNode, 0.071f, hair, Vector3(0f, 0.315f, -0.006f), Vector3(1f, 0.42f, 0.95f))
        for (x in listOf(-0.027f, 0.027f)) {
            sphere(actorNode, 0.009f, white, Vector3(x, 0.28f, 0.064f))
        }

        leftArm = limb(actorNode, 0.014f, 0.085f, skin, Vector3(-0.06f, 0.16f, 0f))
        rightArm = limb(actorNode, 0.014f, 0.085f, skin, Vector3(0.06f, 0.16f, 0f))
        leftLeg = limb(actorNode, 0.018f, 0.095f, blue, Vector3(-0.025f, 0.075f, 0f))
        rightLeg = limb(actorNode, 0.018f, 0.095f, blue, Vector3(0.025f, 0.075f, 0f))
        sphere(actorNode, 0.023f, white, Vector3(-0.026f, 0.025f, 0.015f), Vector3(1.4f, 0.55f, 1.8f))
        sphere(actorNode, 0.023f, white, Vector3(0.026f, 0.025f, 0.015f), Vector3(1.4f, 0.55f, 1.8f))
    }

    private fun updateRunner(deltaSeconds: Float) {
        val currentActor = actor ?: return
        val magnitude = sqrt(inputX * inputX + inputY * inputY)
        val running = magnitude > 0.08f
        if (running) {
            val dt = deltaSeconds.coerceAtMost(0.05f)
            val directionX = inputX / magnitude
            val directionZ = -inputY / magnitude
            positionX += directionX * dt * 0.35f
            positionZ += directionZ * dt * 0.35f
            currentActor.localRotation = Quaternion.axisAngle(
                Vector3.up(),
                Math.toDegrees(atan2(directionX, directionZ).toDouble()).toFloat()
            )
            elapsed += dt * 12f
        } else {
            elapsed = 0f
        }

        val bob = if (running) sin(elapsed) * 0.012f else 0f
        currentActor.localPosition = Vector3(positionX, bob, positionZ)
        shadow?.localPosition = Vector3(positionX, 0.004f, positionZ)
        val swing = if (running) cos(elapsed) * 38f else 0f
        leftLeg?.localRotation = Quaternion.axisAngle(Vector3.right(), swing)
        rightLeg?.localRotation = Quaternion.axisAngle(Vector3.right(), -swing)
        leftArm?.localRotation = Quaternion.axisAngle(Vector3.right(), -swing)
        rightArm?.localRotation = Quaternion.axisAngle(Vector3.right(), swing)
    }

    private fun resetGame() {
        anchorNode?.anchor?.detach()
        anchorNode?.setParent(null)
        anchorNode = null
        actor = null
        shadow = null
        leftArm = null
        rightArm = null
        leftLeg = null
        rightLeg = null
        inputX = 0f
        inputY = 0f
        positionX = 0f
        positionZ = 0f
        elapsed = 0f
        joystick.visibility = View.GONE
        resetButton.visibility = View.GONE
        hint.text = "Наведите камеру на стол и коснитесь поверхности"
    }

    private fun roundedBackground(color: Int, radiusDp: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp.toInt()).toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private class JoystickView(context: android.content.Context) : View(context) {
        var onValueChanged: ((Float, Float) -> Unit)? = null
        private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x66000000
            style = Paint.Style.FILL
        }
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCFFFFFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = dp(2).toFloat()
        }
        private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xEEFFFFFF.toInt()
            style = Paint.Style.FILL
        }
        private val center = PointF()
        private val knob = PointF()
        private var maxTravel = 1f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            center.set(width / 2f, height / 2f)
            maxTravel = width.coerceAtMost(height) * 0.28f
            val baseRadius = width.coerceAtMost(height) * 0.38f
            canvas.drawCircle(center.x, center.y, baseRadius, basePaint)
            canvas.drawCircle(center.x, center.y, baseRadius, ringPaint)
            canvas.drawCircle(knob.x.takeIf { it != 0f } ?: center.x,
                knob.y.takeIf { it != 0f } ?: center.y, width * 0.13f, knobPaint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    val cx = width / 2f
                    val cy = height / 2f
                    val dx = event.x - cx
                    val dy = event.y - cy
                    val distance = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                    val scale = (maxTravel / distance).coerceAtMost(1f)
                    val x = dx * scale
                    val y = dy * scale
                    knob.set(cx + x, cy + y)
                    onValueChanged?.invoke(x / maxTravel, y / maxTravel)
                    invalidate()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    knob.set(width / 2f, height / 2f)
                    onValueChanged?.invoke(0f, 0f)
                    invalidate()
                }
                else -> return false
            }
            return true
        }

        private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    }
}
