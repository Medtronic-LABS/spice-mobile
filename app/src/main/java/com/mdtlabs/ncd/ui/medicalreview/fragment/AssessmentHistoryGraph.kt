package com.mdtlabs.ncd.ui.medicalreview.fragment
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import com.github.mikephil.charting.listener.ChartTouchListener
import com.github.mikephil.charting.listener.OnChartGestureListener
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.data.model.BPResponse
import com.mdtlabs.ncd.data.model.BloodGlucose
import com.mdtlabs.ncd.databinding.ActivityTestBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.ui.BaseFragment
import com.mdtlabs.ncd.ui.CustomMarkerView
import java.text.DateFormat
import java.text.SimpleDateFormat
import kotlin.collections.ArrayList


class AssessmentHistoryGraph : BaseFragment(), OnChartGestureListener, OnChartValueSelectedListener,
    View.OnClickListener {

    private var isBPSummary: Boolean = false
    private var graphDetails: ArrayList<Any>? = null
    lateinit var binding: ActivityTestBinding
    var dateList = ArrayList<String>()
    var option: Int = 1
    private var systolicXYValues: ArrayList<Entry>? = null
    private var diastolicXYValues: ArrayList<Entry>? = null
    private var pulseXYValues: ArrayList<Entry>? = null
    private var lineDataSets: ArrayList<ILineDataSet>? = null
    private val dateFormat: DateFormat = SimpleDateFormat("dd-MMM-yyyy")


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            it.getString(AssessmentHistoryFragment.TAG)?.let { tag ->
                isBPSummary = (tag == AssessmentHistoryFragment.BP_TAG)
            }
            it.getSerializable(IntentConstants.graphDetails)?.let { list ->
                graphDetails = list as? ArrayList<Any>
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = ActivityTestBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnSwitch.setOnClickListener(this)
        graphDetails?.let { list ->
            setGraphProperty(binding.lineChart, 1, list.size.toFloat())
        }
    }

    private fun setGraphProperty(lineChart: LineChart, option: Int, limit: Float) {
        if (!lineChart.isEmpty) { // reset graph when frequency changed
            lineChart.moveViewToX(0f)
            lineChart.resetZoom()
            lineChart.fitScreen()
            lineChart.clearValues()
            lineChart.clear()
        }
        lineChart.description.isEnabled = false
        // enable touch gestures
        // enable touch gestures
        lineChart.setTouchEnabled(true)
        lineChart.dragDecelerationFrictionCoef = 0.9f
        // enable scaling and dragging
        // enable scaling and dragging
        lineChart.isDragEnabled = true
        lineChart.setScaleEnabled(true)

        lineChart.isScaleXEnabled = true
        lineChart.setBackgroundColor(Color.parseColor("#ffffff")) //set whatever color you prefer

        lineChart.setDrawGridBackground(false) // this is a must

        lineChart.setDrawBorders(false)
        lineChart.setOnChartValueSelectedListener(this)

        // set offsets to display label values without clip.
        lineChart.zoom(1.0f, 0f, 1f, 0f)
        lineChart.invalidate()
        loadChartData(limit)
        plotGraph()
        // get the legend (only possible after setting data)
        /** */
        // get the legend (only possible after setting data)
        val legend = lineChart.legend
        legend.yOffset = 20f
        legend.isEnabled = true
        val markerView = AssessmentMarkerView(
            requireContext(),
            R.layout.custom_marker_view_layout,
            systolicXYValues,
            diastolicXYValues,
            dateList,
            isBPSummary
        )
        lineChart.marker = markerView
        val xAxis = lineChart.xAxis
        xAxis.setDrawGridLines(true)
        xAxis.axisMinimum = 0f
        xAxis.setCenterAxisLabels(false)
        xAxis.spaceMax = 1f
        xAxis.isEnabled = true
        xAxis.labelRotationAngle = 45f
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.typeface = Typeface.SANS_SERIF
        xAxis.typeface = Typeface.DEFAULT_BOLD
        xAxis.textColor = ContextCompat.getColor(requireContext(), R.color.graph_xaxis_textcolor)
        xAxis.setDrawAxisLine(true)
        xAxis.gridColor = ContextCompat.getColor(requireContext(), R.color.graph_limit_linecolor)
        xAxis.isGranularityEnabled = true
        xAxis.granularity = 1f
        binding.lineChart.xAxis.valueFormatter = object : ValueFormatter() {
            override
            fun getFormattedValue(value: Float): String {
                return if (value < dateList.size) {
                    dateList[(value).toInt()]
                } else {
                    value.toString()
                }
            }
        }

        val yAxisLeft = lineChart.axisLeft
        yAxisLeft.setPosition(YAxis.YAxisLabelPosition.OUTSIDE_CHART)
        yAxisLeft.setDrawGridLines(true)
        yAxisLeft.setDrawAxisLine(true)
        yAxisLeft.axisMinimum = 0f
        yAxisLeft.axisMaximum = if (isBPSummary) 300f else 30f
        yAxisLeft.yOffset = 1f
        yAxisLeft.isEnabled = true
        yAxisLeft.typeface = Typeface.SANS_SERIF
        yAxisLeft.typeface = Typeface.DEFAULT_BOLD
        yAxisLeft.textColor = ContextCompat.getColor(requireContext(), R.color.graph_xaxis_textcolor)
        yAxisLeft.gridColor = ContextCompat.getColor(requireContext(), R.color.graph_limit_linecolor)
        val yAxisRight = lineChart.axisRight
        yAxisRight.isEnabled = false

        val limitLine1 = LimitLine(if (isBPSummary) 50f else 0f, "Min Value")
        limitLine1.lineWidth = 1f
        limitLine1.enableDashedLine(10f, 10f, 0f)
        limitLine1.labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
        limitLine1.textSize = 10f
        limitLine1.lineColor = requireContext().getColor(R.color.target_bp_color)

        val limitLine2 = LimitLine(if (isBPSummary) 300f else 30f, "Max Value")
        limitLine2.lineWidth = 1f
        limitLine2.enableDashedLine(10f, 10f, 0f)
        limitLine2.labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
        limitLine2.textSize = 10f
        limitLine2.lineColor = requireContext().getColor(R.color.target_bp_color)

        //  ll1.setTypeface(tf);
        yAxisLeft.removeAllLimitLines() // reset all limit lines to avoid overlapping lines
        binding.lineChart.isScaleYEnabled = false
        yAxisLeft.addLimitLine(limitLine1)
        yAxisLeft.addLimitLine(limitLine2)
        if (option == 1) {
            lineChart.setVisibleXRangeMaximum(7f)
        } else {
            binding.lineChart.zoomToCenter(limit / 7f, 0f)
        }
        binding.lineChart.moveViewToX(limit)
        lineChart.invalidate()

    }

    private fun loadChartData(limit: Float) {
        diastolicXYValues = ArrayList()
        systolicXYValues = ArrayList()
        dateList = ArrayList()
        // pulseXYValues = ArrayList()

        graphDetails?.apply {
            forEachIndexed { index, assessmentHistoryGraph ->
                (assessmentHistoryGraph as? BPResponse)?.let { bpResponse ->
                    systolicXYValues?.add(Entry(index.toFloat(), bpResponse.avg_systolic.toFloat()))
                    diastolicXYValues?.add(Entry(index.toFloat(), bpResponse.avg_diastolic.toFloat()))
                    dateList?.add(DateUtils.convertDateTimeToDate(bpResponse.created_at,
                        DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ, DateUtils.DATE_FORMAT_ddMMMyyyy
                    ))
                }
                (assessmentHistoryGraph as? BloodGlucose)?.let { bgResponse ->
                    bgResponse.glucose_value?.let { glucose_value ->
                        if (bgResponse.glucose_type == DefinedParams.RBS) {
                            systolicXYValues?.add(Entry(index.toFloat(), glucose_value.toFloat()))
                        } else if (bgResponse.glucose_type == DefinedParams.FBS) {
                            diastolicXYValues?.add(Entry(index.toFloat(), glucose_value.toFloat()))
                        }
                        dateList?.add(DateUtils.convertDateTimeToDate(bgResponse.created_at,
                            DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ, DateUtils.DATE_FORMAT_ddMMMyyyy
                        ))
                    }
                }
            }
        }
    }

    private fun plotGraph() {
        val diastolicDataSet = LineDataSet(diastolicXYValues, "Diastolic")
        val systolicDataSet = LineDataSet(systolicXYValues, "Systolic")
        val pulseDataSet = LineDataSet(pulseXYValues, "Pulse")
        systolicDataSet.color = requireContext().getColor(R.color.primary_medium_blue)
        systolicDataSet.lineWidth = 2f
        //Change color on selction of point , 2. Drawing VerticalLine on selection
        //Change color on selction of point , 2. Drawing VerticalLine on selection
        systolicDataSet.highLightColor =
            requireContext().getColor(R.color.primary_medium_blue)
        systolicDataSet.setDrawHorizontalHighlightIndicator(false)

        systolicDataSet.circleRadius = 5f

        systolicDataSet.setDrawCircleHole(true)
        //for different circle color around
        systolicDataSet.setCircleColors(requireContext().getColor(R.color.primary_medium_blue))

        //Removing values
        systolicDataSet.setDrawValues(false)
        systolicDataSet.axisDependency = YAxis.AxisDependency.LEFT
        systolicDataSet.color = requireContext().getColor(R.color.primary_medium_blue)
        systolicDataSet.lineWidth = 1.5f
        systolicDataSet.setDrawCircles(true)
        systolicDataSet.fillAlpha = 0
        systolicDataSet.fillColor = requireContext().getColor(R.color.primary_medium_blue)
        systolicDataSet.highLightColor =
            ContextCompat.getColor(requireContext(), R.color.primary_medium_blue)
        systolicDataSet.setDrawCircleHole(false)

        diastolicDataSet.color =
            ContextCompat.getColor(requireContext(), R.color.ncd_accent)
        diastolicDataSet.lineWidth = 2f
        //Change color on selction of point , 2. Drawing VerticalLine on selection
        //Change color on selction of point , 2. Drawing VerticalLine on selection
        diastolicDataSet.highLightColor =
            ContextCompat.getColor(requireContext(), R.color.ncd_accent)
        diastolicDataSet.setDrawHorizontalHighlightIndicator(false)
        diastolicDataSet.circleRadius = 5f //setCircleSize(5f);

        diastolicDataSet.setDrawCircleHole(false)
        //for different circle color around
        //for different circle color around
        diastolicDataSet.setCircleColors(requireContext().getColor(R.color.ncd_accent))
        diastolicDataSet.setDrawValues(false)

        pulseDataSet.color = Color.TRANSPARENT //for devider_line

        pulseDataSet.lineWidth = 0f
        pulseDataSet.highLightColor =
            ContextCompat.getColor(requireContext(), R.color.pulse_graph_color)
        pulseDataSet.setDrawHorizontalHighlightIndicator(false)
        pulseDataSet.circleRadius = 4f
        pulseDataSet.setDrawCircleHole(false)
        pulseDataSet.setCircleColor(
            ContextCompat.getColor(
                requireContext(),
                R.color.pulse_graph_color
            )
        )

        //Removing values
        pulseDataSet.setDrawValues(false)
        lineDataSets = ArrayList()
        // create a data object with the datasets
        // Don't change the Data Set order added here sys, dia, pulse as its dependant for marker.
        lineDataSets?.add(systolicDataSet)
        lineDataSets?.add(diastolicDataSet)
        lineDataSets?.add(pulseDataSet)
        val data = LineData(lineDataSets)
        // set data
        binding.lineChart.data = data
    }

    override fun onChartGestureStart(
        me: MotionEvent?,
        lastPerformedGesture: ChartTouchListener.ChartGesture?
    ) {
    }

    override fun onChartGestureEnd(
        me: MotionEvent?,
        lastPerformedGesture: ChartTouchListener.ChartGesture?
    ) {
    }

    override fun onChartLongPressed(me: MotionEvent?) {
    }

    override fun onChartDoubleTapped(me: MotionEvent?) {
    }

    override fun onChartSingleTapped(me: MotionEvent?) {
    }

    override fun onChartFling(
        me1: MotionEvent?,
        me2: MotionEvent?,
        velocityX: Float,
        velocityY: Float
    ) {
    }

    override fun onChartScale(me: MotionEvent?, scaleX: Float, scaleY: Float) {

    }

    override fun onChartTranslate(me: MotionEvent?, dX: Float, dY: Float) {
    }

    override fun onValueSelected(e: Entry?, h: Highlight?) {

    }

    override fun onNothingSelected() {

    }

    override fun onClick(p0: View?) {
        option = if (option == 1) {
            setGraphProperty(binding.lineChart, 2, 30f)
            2
        } else {
            setGraphProperty(binding.lineChart, 1, 30f)
            1
        }
    }
}