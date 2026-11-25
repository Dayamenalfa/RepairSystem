export function PrivacyPage() {
  return (
    <main className="mx-auto max-w-page px-6 py-section">
      <h1 className="text-display-sm text-carbon md:text-display">
        Política de Tratamiento de Datos
      </h1>
      <p className="mt-4 text-ash">Última actualización: Noviembre de 2026</p>

      <div className="mt-8 flex flex-col gap-6 text-body text-carbon">
        <section>
          <h2 className="text-heading text-carbon">1. Identificación del Responsable</h2>
          <p className="mt-2">
            RepairSystem, con domicilio en Valledupar, Colombia, es el responsable del tratamiento
            de los datos personales que usted nos proporciona a través de esta plataforma.
          </p>
        </section>

        <section>
          <h2 className="text-heading text-carbon">2. Finalidad del Tratamiento</h2>
          <p className="mt-2">
            Los datos personales recolectados (nombres, apellidos, documento de identidad, correo
            electrónico, teléfono y dirección) tienen como finalidad:
          </p>
          <ul className="mt-2 list-inside list-disc space-y-1">
            <li>Gestionar las órdenes de reparación de sus dispositivos.</li>
            <li>Contactarlo para informarle sobre el estado de su reparación o cotización.</li>
            <li>Coordinar la recogida y entrega a domicilio.</li>
            <li>Enviar notificaciones y promociones del taller (siempre que usted lo autorice).</li>
          </ul>
        </section>

        <section>
          <h2 className="text-heading text-carbon">3. Derechos del Titular</h2>
          <p className="mt-2">
            De conformidad con la Ley 1581 de 2012, usted tiene derecho a conocer, actualizar,
            rectificar y suprimir su información personal. Puede ejercer estos derechos
            contactándonos a través de nuestro correo electrónico de atención al cliente o desde la
            configuración de su perfil.
          </p>
        </section>

        <section>
          <h2 className="text-heading text-carbon">4. Seguridad de la Información</h2>
          <p className="mt-2">
            Implementamos medidas de seguridad técnicas y administrativas para proteger sus datos
            contra acceso no autorizado, pérdida o alteración.
          </p>
        </section>
      </div>
    </main>
  )
}
