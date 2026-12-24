import { useEffect } from 'react';
import { useLocation } from 'react-router-dom';
import Navbar from '../components/layout/Navbar';
import LandingHero from '../components/landing/LandingHero';
import ActionCards from '../components/landing/ActionCards';
import PublicLedgerBanner from '../components/landing/PublicLedgerBanner';
import CampaignsSection from '../components/landing/CampaignsSection';
import CommunityCharter from '../components/landing/CommunityCharter';
import CtaBanner from '../components/landing/CtaBanner';
import Footer from '../components/layout/Footer';
import './LandingPage.css';

export default function LandingPage({ user }) {
  const { hash, key } = useLocation();

  // Links such as /#charter come from every page, so scroll once this page is there
  useEffect(() => {
    if (hash) document.getElementById(hash.slice(1))?.scrollIntoView();
  }, [hash, key]);

  return (
    <div className="tk-landing-page">
      <Navbar user={user} />
      <main>
        <LandingHero />
        <ActionCards user={user} />
        <PublicLedgerBanner />
        <CampaignsSection />
        <CommunityCharter />
        <CtaBanner user={user} />
      </main>
      <Footer />
    </div>
  );
}
