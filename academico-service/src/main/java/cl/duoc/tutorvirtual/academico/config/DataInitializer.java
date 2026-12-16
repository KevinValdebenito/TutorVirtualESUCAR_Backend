package cl.duoc.tutorvirtual.academico.config;

import cl.duoc.tutorvirtual.academico.model.Avance;
import cl.duoc.tutorvirtual.academico.model.EstadoHito;
import cl.duoc.tutorvirtual.academico.model.Hito;
import cl.duoc.tutorvirtual.academico.model.PreguntaFrecuente;
import cl.duoc.tutorvirtual.academico.repository.AvanceRepository;
import cl.duoc.tutorvirtual.academico.repository.HitoRepository;
import cl.duoc.tutorvirtual.academico.repository.PreguntaFrecuenteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Carga inicial de Hitos (Calendario Académico ESUCAR 2026), Avances y FAQs por capítulo.
 */
@Component
@Order(2)
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final HitoRepository hitoRepository;
    private final AvanceRepository avanceRepository;
    private final PreguntaFrecuenteRepository faqRepository;

    @Override
    public void run(String... args) {
        if (hitoRepository.count() == 0) {
            List<Hito> hitos = hitoRepository.saveAll(List.of(
                    Hito.builder()
                            .titulo("Hito 1: Planteamiento del Problema (Estado de Avance 1)")
                            .descripcion("Definir el problema de investigación en seguridad pública, pregunta central, justificación, delimitación y objetivos general y específicos.")
                            .formatoRequerido("Documento Word / PDF bajo norma institucional ESUCAR y APA 7")
                            .fechaLimite("24/04/2026")
                            .estado(EstadoHito.EN_DESARROLLO)
                            .porcentajeAvance(40)
                            .ponderacion("20%")
                            .asignatura("Trabajo de Título II")
                            .comentariosDocente("Revisar delimitación territorial y temporal en la comuna asignada.")
                            .criteriosEvaluacion("Problema claramente delimitado\nPregunta de investigación coherente\nObjetivos general y específicos alineados con matriz de consistencia")
                            .build(),
                    Hito.builder()
                            .titulo("Hito 2: Marco Teórico y Legal (Estado de Avance 2)")
                            .descripcion("Compilación de estado del arte, bases teóricas, marco conceptual, normativa legal chilena y doctrina institucional bajo APA 7.")
                            .formatoRequerido("Documento Word / PDF revisado por Turnitin y APA 7")
                            .fechaLimite("29/05/2026")
                            .estado(EstadoHito.POR_INICIAR)
                            .porcentajeAvance(0)
                            .ponderacion("30%")
                            .asignatura("Trabajo de Título II")
                            .comentariosDocente("")
                            .criteriosEvaluacion("Fuentes académicas pertinentes (últimos 5-10 años)\nMarco legal e institucional incorporado\nCitas y referencias bajo norma APA 7ma edición")
                            .build(),
                    Hito.builder()
                            .titulo("Hito 3: Diseño Metodológico (Estado de Avance 3)")
                            .descripcion("Definición de enfoque (Estudio de Caso / cualitativo / cuantitativo / mixto), población, muestra, instrumentos validados y resguardos éticos.")
                            .formatoRequerido("Documento Word / PDF + anexos de instrumentos y consentimientos")
                            .fechaLimite("28/08/2026")
                            .estado(EstadoHito.POR_INICIAR)
                            .porcentajeAvance(0)
                            .ponderacion("20%")
                            .asignatura("Trabajo de Título II")
                            .comentariosDocente("")
                            .criteriosEvaluacion("Enfoque y diseño metodológico justificados\nPoblación, criterios de inclusión/exclusión e instrumentos definidos\nConsideraciones éticas y consentimiento informado descritos")
                            .build(),
                    Hito.builder()
                            .titulo("Hito 4: Recolección y Análisis de Resultados (Estado de Avance 4)")
                            .descripcion("Aplicación de instrumentos, procesamiento de datos, tablas y figuras comentadas, discusión contrastada con el marco teórico.")
                            .formatoRequerido("Documento Word / PDF + planillas o libro de códigos en anexos")
                            .fechaLimite("02/10/2026")
                            .estado(EstadoHito.POR_INICIAR)
                            .porcentajeAvance(0)
                            .ponderacion("30%")
                            .asignatura("Trabajo de Título II")
                            .comentariosDocente("")
                            .criteriosEvaluacion("Datos registrados y anonimizados correctamente\nAnálisis ordenado por cada objetivo específico\nDiscusión contrastada con antecedentes del marco teórico")
                            .build(),
                    Hito.builder()
                            .titulo("Hito 5: Informe Final y Defensa Solemne")
                            .descripcion("Consolidación del informe final, conclusiones, propuesta de mejora institucional y defensa solemne de 20 a 25 minutos (16 al 20 de noviembre 2026).")
                            .formatoRequerido("Informe Final PDF + Presentación Defensa (20-25 min) + Turnitin")
                            .fechaLimite("06/11/2026")
                            .estado(EstadoHito.POR_INICIAR)
                            .porcentajeAvance(0)
                            .ponderacion("50%")
                            .asignatura("Trabajo de Título II")
                            .comentariosDocente("")
                            .criteriosEvaluacion("Informe completo verificado con checklist ESUCAR y Turnitin\nPropuesta de mejora viable para la institución\nPresentación ensayada para defensa solemne (20-25 minutos)")
                            .build()
            ));

            if (avanceRepository.count() == 0 && !hitos.isEmpty()) {
                Long primerHitoId = hitos.get(0).getId();
                avanceRepository.saveAll(List.of(
                        Avance.builder()
                                .hitoId(primerHitoId)
                                .autorUsuarioId(1L)
                                .titulo("Redacción preliminar de objetivos")
                                .descripcion("Se redactó el objetivo general y 3 objetivos específicos alineados a la pauta y matriz de consistencia.")
                                .fecha("10/04/2026")
                                .horasDedicadas(4)
                                .autorEmail("rodrigo.morales@esucar.cl")
                                .build(),
                        Avance.builder()
                                .hitoId(primerHitoId)
                                .autorUsuarioId(1L)
                                .titulo("Recopilación de antecedentes institucionales")
                                .descripcion("Se revisaron estadísticas oficiales de patrullaje preventivo y normativa vigente de Carabineros de Chile.")
                                .fecha("15/04/2026")
                                .horasDedicadas(3)
                                .autorEmail("rodrigo.morales@esucar.cl")
                                .build()
                ));
            }
        }

        if (faqRepository.count() == 0) {
            faqRepository.saveAll(List.of(
                    PreguntaFrecuente.builder()
                            .categoria("Norma APA")
                            .pregunta("¿Cómo citar una ley o decreto institucional en APA 7ma edición?")
                            .respuesta("Indica el organismo emisor (ej. Carabineros de Chile o Ministerio del Interior), el año entre paréntesis, el título de la ordenanza o ley en cursiva y la fuente oficial (Diario Oficial o repositorio institucional).")
                            .build(),
                    PreguntaFrecuente.builder()
                            .categoria("Norma APA")
                            .pregunta("¿Cómo evito el plagio y qué software utiliza ESUCAR?")
                            .respuesta("Cita toda idea ajena incluso al parafrasear, diferencia las citas textuales del parafraseo según APA 7 y revisa el documento antes de la entrega final con el software antiplagio institucional Turnitin.")
                            .build(),
                    PreguntaFrecuente.builder()
                            .categoria("Planteamiento")
                            .pregunta("¿Cómo redactar correctamente el objetivo general?")
                            .respuesta("Usa un solo verbo en infinitivo alineado al alcance (Analizar, Determinar, Describir, Evaluar), indica el objeto de estudio, la unidad de análisis y la delimitación espacial y temporal.")
                            .build(),
                    PreguntaFrecuente.builder()
                            .categoria("Planteamiento")
                            .pregunta("¿Qué es la matriz de consistencia y por qué es tan útil?")
                            .respuesta("Es una tabla que alinea problema, preguntas, objetivos general y específicos, hipótesis o supuestos, variables o categorías, dimensiones, técnicas e instrumentos. Permite detectar incoherencias y preparar la defensa.")
                            .build(),
                    PreguntaFrecuente.builder()
                            .categoria("Marco Teórico")
                            .pregunta("¿Dónde buscar fuentes confiables para el estado del arte?")
                            .respuesta("Prioriza bases académicas (Scopus, Web of Science, SciELO, Redalyc, Dialnet), Google Académico, repositorios universitarios, normativa oficial de Carabineros y organismos como INE, CEPAL o ministerios (idealmente últimos 5 a 10 años).")
                            .build(),
                    PreguntaFrecuente.builder()
                            .categoria("Metodología")
                            .pregunta("¿Qué diferencia existe entre enfoque cualitativo, cuantitativo y mixto?")
                            .respuesta("El cuantitativo mide variables numéricas y estadísticas (ej. tasas delictuales o tiempos de respuesta); el cualitativo comprende percepciones y experiencias (Estudio de Caso, entrevistas); el mixto integra ambos enfoques.")
                            .build(),
                    PreguntaFrecuente.builder()
                            .categoria("Metodología")
                            .pregunta("¿Cómo se valida un instrumento de recolección propio?")
                            .respuesta("Mediante juicio de expertos (3 a 5 jueces que evalúan claridad, pertinencia y coherencia), prueba piloto en un grupo similar a la muestra y, en estudios cuantitativos, cálculo de confiabilidad como alfa de Cronbach (≥ 0,70).")
                            .build(),
                    PreguntaFrecuente.builder()
                            .categoria("Resultados")
                            .pregunta("¿Cómo protejo la identidad de los participantes en citas textuales?")
                            .respuesta("Utiliza códigos anonimizados (E1, E2, Docente A, Funcionario 1) y elimina nombres propios, unidades específicas u otros datos que permitan identificar a las personas.")
                            .build(),
                    PreguntaFrecuente.builder()
                            .categoria("Formato")
                            .pregunta("¿Cuáles son los márgenes y tipografía oficial del informe ESUCAR?")
                            .respuesta("Márgenes de 2,54 cm en los cuatro costados, interlineado 1,5, tipografía Arial o Times New Roman de 12 puntos, con tablas y figuras numeradas, tituladas y comentadas en el texto.")
                            .build(),
                    PreguntaFrecuente.builder()
                            .categoria("Defensa y Entregas")
                            .pregunta("¿Cómo debo preparar la defensa solemne de Trabajo de Título?")
                            .respuesta("El instructivo ESUCAR contempla una presentación de 20 a 25 minutos enfocada en problema, objetivos, metodología, resultados clave y conclusiones. Se recomienda ensayar al menos 4 veces para dominar tiempos y oratoria.")
                            .build()
            ));
        }
    }
}
