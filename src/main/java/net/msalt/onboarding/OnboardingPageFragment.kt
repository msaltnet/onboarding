package net.msalt.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnAttach
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import net.msalt.onboarding.databinding.FragmentOnboardingPageBinding

/**
 * 개별 온보딩 페이지를 표시하는 Fragment
 */
class OnboardingPageFragment : Fragment() {

    private var _binding: FragmentOnboardingPageBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingPageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        keepScrolledTextBelowStatusBar()

        arguments?.let { bundle ->
            val imageRes = bundle.getInt(ARG_IMAGE_RES)
            val title = bundle.getString(ARG_TITLE) ?: ""
            val description = bundle.getString(ARG_DESCRIPTION) ?: ""

            binding.imageOnboarding.setImageResource(imageRes)
            binding.textTitle.text = title
            binding.textDescription.text = description
        }
    }

    /**
     * 화면이 상태 표시줄 뒤까지 그려질 때 스크롤한 글자가 그 아래로 지나가지 않게 합니다.
     * 페이지 위 여백의 일부를 스크롤 영역 밖으로 옮기므로, 인셋이 그 여백보다 크지 않으면
     * 스크롤 전 배치는 그대로입니다.
     */
    private fun keepScrolledTextBelowStatusBar() {
        val page = binding.layoutOnboardingPage
        val pagePadding = page.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(binding.scrollOnboardingPage) { scroll, insets ->
            val top = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            ).top
            scroll.updatePadding(top = top)
            page.updatePadding(top = maxOf(pagePadding - top, 0))
            insets
        }
        // ViewPager2는 장을 나중에 붙이므로 그때 인셋을 다시 요청합니다.
        binding.scrollOnboardingPage.doOnAttach(ViewCompat::requestApplyInsets)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_IMAGE_RES = "image_res"
        private const val ARG_TITLE = "title"
        private const val ARG_DESCRIPTION = "description"

        fun newInstance(page: OnboardingPage): OnboardingPageFragment {
            return OnboardingPageFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_IMAGE_RES, page.imageRes)
                    putString(ARG_TITLE, page.title)
                    putString(ARG_DESCRIPTION, page.description)
                }
            }
        }
    }
}
