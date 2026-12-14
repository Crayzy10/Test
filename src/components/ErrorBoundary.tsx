import React, { Component, ErrorInfo, ReactNode } from 'react';

interface Props {
  children: ReactNode;
}

interface State {
  hasError: boolean;
  errorMessage: string;
}

export class ErrorBoundary extends Component<Props, State> {
  constructor(props: Props) {
    super(props);
    this.state = { hasError: false, errorMessage: '' };
  }

  static getDerivedStateFromError(error: Error): State {
    return {
      hasError: true,
      errorMessage: error.message || 'Đã xảy ra lỗi không mong muốn.',
    };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error('App ErrorBoundary caught:', error, info);
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="w-full h-full flex items-center justify-center bg-[#07101f] p-6">
          <div className="max-w-md w-full rounded-2xl bg-[#0b1628] border border-amber-400/70 p-6 text-center space-y-4 shadow-2xl">
            <h2 className="text-lg font-extrabold text-amber-400 font-display-xianxia">
              Sự cố kết nối dữ liệu
            </h2>
            <p className="text-xs text-slate-300 break-words leading-relaxed">
              {this.state.errorMessage}
            </p>
            <button
              type="button"
              onClick={() => window.location.reload()}
              className="px-5 py-2.5 rounded-xl bg-amber-400 text-[#07101f] font-bold text-sm hover:bg-amber-300 transition-colors cursor-pointer"
            >
              Tải lại trò chơi
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}
