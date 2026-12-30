import SwiftUI

struct SectionHeader: View {
    let title: String
    init(_ title: String) { self.title = title }
    init(title: String) { self.title = title }
    var body: some View {
        HStack {
            Text(title)
                .font(.subheadline.weight(.semibold))
                .foregroundColor(.secondary)
            Spacer()
        }
        .padding(.horizontal, 20)
        .padding(.top, 14)
        .padding(.bottom, 6)
    }
}

struct MiuixCard<Content: View>: View {
    @ViewBuilder var content: Content
    var body: some View {
        VStack(alignment: .leading, spacing: 8) { content }
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .padding(.horizontal, 16)
            .padding(.vertical, 4)
    }
}

struct ResultCard: View {
    let title: String?
    let value: String
    init(title: String? = nil, value: String) {
        self.title = title
        self.value = value
    }
    var body: some View {
        MiuixCard {
            if let title {
                Text(title).font(.caption.weight(.medium)).foregroundColor(.secondary)
            }
            Text(value).font(.system(size: 13)).textSelection(.enabled)
        }
    }
}

struct MiuixButton: View {
    let title: String
    let action: () -> Void
    var primary: Bool = true
    init(title: String, primary: Bool = true, action: @escaping () -> Void) {
        self.title = title
        self.primary = primary
        self.action = action
    }
    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.subheadline.weight(.medium))
                .padding(.horizontal, 14)
                .padding(.vertical, 8)
                .background(primary ? Color.brand : Color.primary.opacity(0.08),
                            in: Capsule())
                .foregroundColor(primary ? .white : .primary)
        }
        .buttonStyle(.plain)
    }
}

struct MiuixToggleRow: View {
    let title: String
    let summary: String?
    @Binding var value: Bool
    init(title: String, summary: String? = nil, value: Binding<Bool>) {
        self.title = title
        self.summary = summary
        self._value = value
    }
    var body: some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(.body)
                if let summary { Text(summary).font(.caption).foregroundColor(.secondary) }
            }
            Spacer()
            Toggle("", isOn: $value).labelsHidden()
        }
        .padding(.vertical, 4)
    }
}

struct MiuixField: View {
    let label: String
    let value: Binding<String>
    var singleLine: Bool = false
    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label).font(.caption).foregroundColor(.secondary)
            if singleLine {
                TextField("", text: value)
                    .textFieldStyle(.roundedBorder)
            } else {
                TextEditor(text: value)
                    .frame(minHeight: 68, maxHeight: 160)
                    .padding(4)
                    .background(Color.primary.opacity(0.05), in: RoundedRectangle(cornerRadius: 10))
            }
        }
    }
}

extension Color {
    static let brand = Color(red: 102.0 / 255.0, green: 85.0 / 255.0, blue: 204.0 / 255.0)
}
