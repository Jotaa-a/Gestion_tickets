import { Component } from 'react';

export default class ErrorBoundary extends Component {
  constructor(props) {
    super(props);
    this.state = { hasError: false, errorMessage: '' };
  }

  static getDerivedStateFromError(error) {
    return {
      hasError: true,
      errorMessage: error?.message || 'Ocurrió un error inesperado al mostrar esta vista.',
    };
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="max-w-xl mx-auto mt-10 bg-white border border-rose-200 rounded-xl p-6">
          <h2 className="text-base font-bold text-rose-800">
            Error al mostrar esta pantalla
          </h2>
          <p className="text-sm text-slate-700 mt-2 font-mono bg-slate-50 p-3 rounded border border-slate-200">
            {this.state.errorMessage}
          </p>
          <button
            type="button"
            onClick={() => this.setState({ hasError: false, errorMessage: '' })}
            className="mt-4 px-4 py-2 rounded-lg bg-[#0B3B70] text-white text-xs font-medium cursor-pointer"
          >
            Reintentar vista
          </button>
        </div>
      );
    }

    return this.props.children;
  }
}