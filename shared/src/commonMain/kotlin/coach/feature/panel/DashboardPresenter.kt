package coach.feature.panel

import coach.core.ui.DateLabels
import coach.data.panel.Metricas
import coach.data.panel.Payload
import coach.feature.panel.body.BodyPresenter
import coach.feature.panel.body.BodyTab
import coach.feature.panel.body.RecoveryPresenter
import coach.feature.panel.energy.EnergyPresenter
import coach.feature.panel.opinion.OpinionPresenter
import coach.feature.panel.running.PerformanceModel
import coach.feature.panel.running.RunningCharts
import coach.feature.panel.running.RunningPresenter
import coach.feature.panel.running.RunningTab
import coach.feature.panel.strength.StrengthPresenter
import coach.feature.panel.strength.StrengthTab
import coach.feature.panel.today.TodayPresenter
import coach.feature.panel.today.TodayTab
import coach.feature.panel.today.WeekSummary

/** Contrato del panel + lo que eligió el usuario (semana de Fuerza y días de recuperación) -> [Dashboard]. */
class DashboardPresenter(private val dates: DateLabels) {
    fun present(payload: Payload, selectedWeek: String?, recoveryDays: Int): Dashboard {
        val metricas = payload.metricas
        return Dashboard(
            header = TodayPresenter.header(metricas.fecha, metricas.semanaActual, payload.estado, dates),
            today = today(payload),
            energy = metricas.energia?.let { EnergyPresenter.energy(it, dates) },
            running = running(payload),
            strength = strength(payload, selectedWeek),
            body = BodyTab(
                composition = BodyPresenter.composition(metricas.composicion, metricas.objetivo.fase, dates),
                nutrition = metricas.nutricion?.let(BodyPresenter::nutrition),
                recovery = RecoveryPresenter.recovery(payload.diario, recoveryDays, metricas.umbrales.suenoObjetivo, dates),
            ),
        )
    }

    private fun today(payload: Payload): TodayTab {
        val metricas = payload.metricas
        return TodayTab(
            readiness = TodayPresenter.readiness(metricas.preparacion),
            signalCards = TodayPresenter.signalCards(metricas, payload.diario),
            weekTiles = WeekSummary.tiles(metricas, payload.diario),
            latestSession = OpinionPresenter.latestOpinion(payload.opiniones, dates),
            alerts = TodayPresenter.alerts(metricas),
            runLink = RunningPresenter.runLink(easyPace(metricas), RunningPresenter.spikes(metricas.carrera.picos)),
            freshness = TodayPresenter.freshness(metricas.frescura, dates),
        )
    }

    private fun running(payload: Payload): RunningTab {
        val metricas = payload.metricas
        val performance = metricas.rendimiento?.let {
            PerformanceModel(
                predictions = RunningPresenter.predictions(it.predicciones),
                vo2 = RunningPresenter.vo2(it.vo2max),
                vo2Chart = RunningCharts.vo2(it.vo2max, dates),
                intensity = RunningPresenter.intensity(it.intensidad),
                efficiency = RunningPresenter.efficiency(it.eficiencia),
                efficiencyChart = RunningCharts.efficiency(it.eficiencia, dates),
            )
        }
        return RunningTab(
            latestRun = OpinionPresenter.latestOpinion(payload.opiniones, dates, "carrera"),
            easyPace = easyPace(metricas),
            spikes = RunningPresenter.spikes(metricas.carrera.picos),
            performance = performance,
            trackDays = RunningPresenter.trackDays(metricas.carrera.diasPista),
            weeks = RunningCharts.weeks(metricas.carrera.semanas, metricas.semanaActual),
            recentRuns = RunningPresenter.recentRuns(metricas.carrera.recientes, dates),
        )
    }

    private fun strength(payload: Payload, selectedWeek: String?): StrengthTab {
        val metricas = payload.metricas
        val fuerza = metricas.fuerza
        val shownWeek = StrengthPresenter.shownWeek(fuerza, selectedWeek)
        return StrengthTab(
            latestSession = OpinionPresenter.latestOpinion(payload.opiniones, dates, "fuerza"),
            review = StrengthPresenter.latestReview(payload.revisiones),
            weekOptions = StrengthPresenter.weekOptions(fuerza, metricas.semanaActual),
            shownWeek = shownWeek,
            muscles = StrengthPresenter.muscles(metricas, shownWeek),
            unmapped = fuerza.sinMapear.keys.toList(),
            e1rm = StrengthPresenter.e1rmRows(fuerza),
        )
    }

    private fun easyPace(metricas: Metricas) = metricas.rendimiento?.let { RunningPresenter.easyPace(it.ritmoRodaje) }
}
