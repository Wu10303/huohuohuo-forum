import {
  Search,
  House,
  Compass,
  MessageCircle,
  Info,
  User,
  LogOut,
  Bell,
  Send,
  Users,
  Heart,
  Bookmark,
  MessageSquare,
  Plus,
  Image as ImageIcon,
  Video,
  X,
  PenLine,
  ShieldCheck,
  Share2,
  Eye,
  Settings,
  Hash
} from 'lucide-vue-next'
import UiButton from '../components/ui/button/UiButton.vue'
import UiInput from '../components/ui/input/UiInput.vue'
import UiCard from '../components/ui/card/UiCard.vue'

const iconMap = {
  IconSearch: Search,
  IconHouse: House,
  IconCompass: Compass,
  IconMessageCircle: MessageCircle,
  IconInfo: Info,
  IconUser: User,
  IconLogOut: LogOut,
  IconBell: Bell,
  IconSend: Send,
  IconUsers: Users,
  IconHeart: Heart,
  IconBookmark: Bookmark,
  IconMessageSquare: MessageSquare,
  IconPlus: Plus,
  IconImage: ImageIcon,
  IconVideo: Video,
  IconX: X,
  IconPenLine: PenLine,
  IconShieldCheck: ShieldCheck,
  IconShare2: Share2,
  IconEye: Eye,
  IconSettings: Settings,
  IconHash: Hash
}

export default {
  install(app) {
    app.component('UiButton', UiButton)
    app.component('UiInput', UiInput)
    app.component('UiCard', UiCard)

    Object.entries(iconMap).forEach(([name, component]) => {
      app.component(name, component)
    })
  },
}
