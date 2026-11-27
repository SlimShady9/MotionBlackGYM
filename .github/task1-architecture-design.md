# task1-architecture-design

Se tomo la desicion de implementar una arquitectura por capas dado algunos detalles tecnicos del proyecto:

1. Dado el purismo de clean architecture. La implementacion de logs mediante alguna api como LOG4J no se permiten directamente dentro de las capas internas (aplicacion). Por lo cual se requeriria una dependecia externa (output port) para este requerimiento tecnico.
2. Dado que la aplicacion requiere una implementacion CRUD sobre la logica de las entidades. El valor agregado de clean architecture no va a poderse aprovechar. Por lo que sus beneficios se perderian y agregarian mas overhead para el ejercicio.
