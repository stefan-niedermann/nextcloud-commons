package it.niedermann.nextcloud.sample

import android.content.Context
import android.util.AttributeSet
import it.niedermann.android.markdown.markwon.MarkwonMarkdownViewer

class InterceptableMarkwonMarkdownViewer : MarkwonMarkdownViewer {
    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    var onImageInterceptedListener: OnImageInterceptedListener? = null

    override fun shouldRenderImage(url: String): Boolean {
        return onImageInterceptedListener?.onImageIntercepted(url)
            ?: super.shouldRenderImage(url)
    }

    interface OnImageInterceptedListener {
        fun onImageIntercepted(url: String): Boolean
    }
}
