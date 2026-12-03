import Foundation

// SlotsCore (modelos compartidos con el Mac) llama a `tr` y `trf` para sus textos.
// En el iPhone, por ahora, devuelven el texto en español tal cual. Cuando la app tenga idioma,
// acá va el catálogo de textos.

func tr(_ key: String) -> String { key }

func trf(_ key: String, _ args: CVarArg...) -> String {
    String(format: key, arguments: args)
}
